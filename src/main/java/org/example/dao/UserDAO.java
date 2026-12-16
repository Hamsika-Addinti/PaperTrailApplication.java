package org.example.dao;
import org.example.util.PasswordUtil;
import org.example.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class UserDAO {

    public boolean registerUser(String name, String email, String password) {

        String query = "INSERT INTO users (name, email, password_hash) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, PasswordUtil.hashPassword(password));

            int result = ps.executeUpdate();

            return result > 0;

        } catch (Exception e) {
            System.out.println("Registration Error: " + e.getMessage());
            return false;
        }
    }
    public boolean loginUser(String email, String password) {

        String query = "SELECT password_hash FROM users WHERE email = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, email);

            var rs = ps.executeQuery();

            if (rs.next()) {
                String storedHash = rs.getString("password_hash");

                return PasswordUtil.verifyPassword(password, storedHash);
            }

        } catch (Exception e) {
            System.out.println("Login Error: " + e.getMessage());
        }

        return false;
    }
}