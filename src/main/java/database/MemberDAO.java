package main.java.database;

import main.java.model.Member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {

    // READ
    public List<Member> getAll() throws SQLException {
        List<Member> list = new ArrayList<>();
        String sql = "SELECT id_member, poin FROM member ORDER BY id_member";
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Member(rs.getString("id_member"), rs.getInt("poin")));
            }
        }
        return list;
    }

    // CREATE
    public boolean insert(Member m) throws SQLException {
        String sql = "INSERT INTO member (id_member, poin) VALUES (?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.getIdMember());
            ps.setInt(2, m.getPoin());
            return ps.executeUpdate() > 0;
        }
    }

    // UPDATE (id_member adalah primary key, jadi hanya poin yang diubah)
    public boolean update(Member m) throws SQLException {
        String sql = "UPDATE member SET poin = ? WHERE id_member = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, m.getPoin());
            ps.setString(2, m.getIdMember());
            return ps.executeUpdate() > 0;
        }
    }

    // DELETE
    public boolean delete(String idMember) throws SQLException {
        String sql = "DELETE FROM member WHERE id_member = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idMember);
            return ps.executeUpdate() > 0;
        }
    }
}
