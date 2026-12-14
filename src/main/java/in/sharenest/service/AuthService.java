
package in.sharenest.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import in.sharenest.db.Database;
import in.sharenest.model.User;
import in.sharenest.util.PasswordUtil;

public class AuthService {

    // REGISTER NEW USER
    public void register(
            String name,
            String email,
            String phone,
            String password
    ) throws SQLException {

        String sql = "INSERT INTO users(full_name,email,phone_number,password_hash) VALUES(?,?,?,?)";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, name);
            p.setString(2, email.toLowerCase());
            p.setString(3, phone);
            p.setString(4, PasswordUtil.hash(password));

            p.executeUpdate();
        }
    }

    // LOGIN
    public User login(
            String email,
            String password
    ) throws SQLException {

        String sql = "SELECT id,full_name,email,phone_number,password_hash,role FROM users WHERE email=?";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, email.toLowerCase());

            try (ResultSet r = p.executeQuery()) {

                if (!r.next() ||
                        !PasswordUtil.verify(
                                password,
                                r.getString("password_hash")
                        )) {
                    return null;
                }

                return new User(
                        r.getInt("id"),
                        r.getString("full_name"),
                        r.getString("email"),
                        r.getString("phone_number"),
                        r.getString("role")
                );
            }
        }
    }

    // UPDATE EXISTING USER PHONE NUMBER
    public boolean updatePhoneNumber(
            int userId,
            String phone
    ) throws SQLException {

        String sql = "UPDATE users SET phone_number=? WHERE id=?";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, phone);
            p.setInt(2, userId);

            return p.executeUpdate() == 1;
        }
    }
}
