package in.sharenest.db;
import java.io.InputStream;
import java.sql.*;
import java.util.Properties;
public final class Database {
 private Database() {}
 public static Connection getConnection() throws SQLException {
  Properties p=new Properties();
  try(InputStream in=Database.class.getClassLoader().getResourceAsStream("db.properties")){
   if(in==null)throw new SQLException("db.properties missing. Copy db.properties.example to db.properties and configure it.");
   p.load(in);
  }catch(java.io.IOException e){throw new SQLException("Cannot read database configuration.",e);}
  String url=p.getProperty("db.url"),user=p.getProperty("db.username"),pass=p.getProperty("db.password");
  if(url==null||user==null||pass==null)throw new SQLException("Database configuration is incomplete.");
  return DriverManager.getConnection(url,user,pass);
 }
}
