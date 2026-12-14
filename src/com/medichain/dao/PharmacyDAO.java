package com.medichain.dao;

import com.medichain.model.Pharmacy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PharmacyDAO {

    public boolean insertPharmacy(Pharmacy pharmacy) throws SQLException {
        if (pharmacy == null) return false;

        boolean hasExplicitId = pharmacy.getId() > 0;
        String sql = hasExplicitId
                ? "INSERT INTO pharmacies (pharmacy_id, name, license_number, city, contact_number) VALUES (?, ?, ?, ?, ?)"
                : "INSERT INTO pharmacies (name, license_number, city, contact_number) VALUES (?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = hasExplicitId
                     ? conn.prepareStatement(sql)
                     : conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            int idx = 1;
            if (hasExplicitId) {
                ps.setInt(idx++, pharmacy.getId());
            }
            ps.setString(idx++, pharmacy.getName());
            ps.setString(idx++, pharmacy.getLicenseNumber());
            ps.setString(idx++, pharmacy.getCity());
            ps.setString(idx, pharmacy.getContactNumber());

            int affected = ps.executeUpdate();
            if (affected > 0 && !hasExplicitId) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        pharmacy.setId(keys.getInt(1));
                    }
                }
            }
            return affected > 0;
        }
    }

    public List<Pharmacy> findAllPharmacies() throws SQLException {
        List<Pharmacy> pharmacies = new ArrayList<>();
        String sql = "SELECT pharmacy_id, name, license_number, city, contact_number " +
                     "FROM pharmacies ORDER BY pharmacy_id ASC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                pharmacies.add(mapResultSetToPharmacy(rs));
            }
        }
        return pharmacies;
    }

    public Optional<Pharmacy> findById(int pharmacyId) throws SQLException {
        String sql = "SELECT pharmacy_id, name, license_number, city, contact_number " +
                     "FROM pharmacies WHERE pharmacy_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, pharmacyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToPharmacy(rs));
                }
            }
        }
        return Optional.empty();
    }

    private Pharmacy mapResultSetToPharmacy(ResultSet rs) throws SQLException {
        return new Pharmacy(
                rs.getInt("pharmacy_id"),
                rs.getString("name"),
                rs.getString("license_number"),
                rs.getString("city"),
                rs.getString("contact_number")
        );
    }
}
