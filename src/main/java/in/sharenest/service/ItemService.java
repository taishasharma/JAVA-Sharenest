package in.sharenest.service;
import in.sharenest.db.Database;
import in.sharenest.model.Item;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
public class ItemService {
 public void addItem(int owner,String name,String category,String description,BigDecimal price)throws SQLException{
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO items(owner_id,item_name,category,description,rental_price) VALUES(?,?,?,?,?)")){
   p.setInt(1,owner);p.setString(2,name);p.setString(3,category);p.setString(4,description);p.setBigDecimal(5,price);p.executeUpdate();
  }
 }
 public List<Item> getAvailableItems(String keyword)throws SQLException{
  String sql="SELECT i.id,i.item_name,i.category,i.description,i.rental_price,u.full_name AS owner_name,i.is_available FROM items i JOIN users u ON i.owner_id=u.id WHERE i.is_available=TRUE AND (LOWER(i.item_name) LIKE ? OR LOWER(i.category) LIKE ? OR LOWER(COALESCE(i.description,'')) LIKE ?) ORDER BY i.id";
  List<Item> items=new ArrayList<>();String q="%"+(keyword==null?"":keyword.toLowerCase())+"%";
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
   p.setString(1,q);p.setString(2,q);p.setString(3,q);try(ResultSet r=p.executeQuery()){while(r.next())items.add(map(r));}
  }return items;
 }
 public List<Item> getMyItems(int owner)throws SQLException{
  List<Item> items=new ArrayList<>();
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("SELECT i.id,i.item_name,i.category,i.description,i.rental_price,u.full_name AS owner_name,i.is_available FROM items i JOIN users u ON i.owner_id=u.id WHERE i.owner_id=? ORDER BY i.id")){
   p.setInt(1,owner);try(ResultSet r=p.executeQuery()){while(r.next())items.add(map(r));}
  }return items;
 }
 public boolean updateItem(int owner,int itemId,String name,String category,String description,BigDecimal price)throws SQLException{
  String sql="UPDATE items SET item_name=?,category=?,description=?,rental_price=? WHERE id=? AND owner_id=? AND is_available=TRUE";
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
   p.setString(1,name);p.setString(2,category);p.setString(3,description);p.setBigDecimal(4,price);p.setInt(5,itemId);p.setInt(6,owner);return p.executeUpdate()==1;
  }
 }
 public boolean deleteItem(int owner,int itemId)throws SQLException{
  String sql="DELETE FROM items WHERE id=? AND owner_id=? AND is_available=TRUE AND NOT EXISTS (SELECT 1 FROM borrowings b WHERE b.item_id=items.id)";
  try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
   p.setInt(1,itemId);p.setInt(2,owner);return p.executeUpdate()==1;
  }
 }

 private Item map(ResultSet r)throws SQLException{return new Item(r.getInt("id"),r.getString("item_name"),r.getString("category"),r.getString("description"),r.getBigDecimal("rental_price"),r.getString("owner_name"),r.getBoolean("is_available"));}
}
