package com.medichain.dao;

import com.medichain.model.MedicalItem;
import com.medichain.model.MedicineBatch;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BatchDAO {

    public boolean insertBatch(MedicineBatch batch) throws SQLException {
        if (batch == null) return false;

        String sql = "INSERT INTO medicine_batches (batch_code, item_code, " +
                     "pharmacy_id, quantity, mfg_date, expiry_date, purchase_cost, aisle, shelf) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, batch.getBatchCode());
            ps.setString(2, batch.getItem() != null ? batch.getItem().getItemCode() : "N/A");
            ps.setInt(3, batch.getPharmacyId());
            ps.setInt(4, batch.getQuantity());
            ps.setDate(5, Date.valueOf(batch.getManufacturingDate()));
            ps.setDate(6, Date.valueOf(batch.getExpiryDate()));
            ps.setDouble(7, batch.getPurchaseCost());
            setNullableInt(ps, 8, batch.getAisle());
            setNullableInt(ps, 9, batch.getShelf());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean upsertBatchQuantity(MedicineBatch batch) throws SQLException {
        if (batch == null) return false;

        String sql = "INSERT INTO medicine_batches (batch_code, item_code, " +
                     "pharmacy_id, quantity, mfg_date, expiry_date, purchase_cost, aisle, shelf) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, batch.getBatchCode());
            ps.setString(2, batch.getItem() != null ? batch.getItem().getItemCode() : "N/A");
            ps.setInt(3, batch.getPharmacyId());
            ps.setInt(4, batch.getQuantity());
            ps.setDate(5, Date.valueOf(batch.getManufacturingDate()));
            ps.setDate(6, Date.valueOf(batch.getExpiryDate()));
            ps.setDouble(7, batch.getPurchaseCost());
            setNullableInt(ps, 8, batch.getAisle());
            setNullableInt(ps, 9, batch.getShelf());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateBatch(MedicineBatch batch) throws SQLException {
        if (batch == null) return false;
        String sql = "UPDATE medicine_batches SET quantity = ?, expiry_date = ?, purchase_cost = ?, " +
                     "aisle = ?, shelf = ? WHERE batch_code = ? AND pharmacy_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, batch.getQuantity());
            ps.setDate(2, Date.valueOf(batch.getExpiryDate()));
            ps.setDouble(3, batch.getPurchaseCost());
            setNullableInt(ps, 4, batch.getAisle());
            setNullableInt(ps, 5, batch.getShelf());
            ps.setString(6, batch.getBatchCode());
            ps.setInt(7, batch.getPharmacyId());

            return ps.executeUpdate() > 0;
        }
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value != null) {
            ps.setInt(index, value);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }

    public Optional<MedicineBatch> findByBatchCode(String batchCode, int pharmacyId) throws SQLException {
        String sql = "SELECT b.batch_code, b.item_code, m.item_name, m.manufacturer, b.pharmacy_id, b.quantity, " +
                     "b.mfg_date, b.expiry_date, b.purchase_cost, b.aisle, b.shelf, m.dosage_form, m.base_price " +
                     "FROM medicine_batches b " +
                     "LEFT JOIN medicines m ON b.item_code = m.item_code " +
                     "WHERE b.batch_code = ? AND b.pharmacy_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, batchCode);
            ps.setInt(2, pharmacyId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToBatch(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<MedicineBatch> findAllBatches() throws SQLException {
        List<MedicineBatch> batches = new ArrayList<>();
        String sql = "SELECT b.batch_code, b.item_code, m.item_name, m.manufacturer, b.pharmacy_id, b.quantity, " +
                     "b.mfg_date, b.expiry_date, b.purchase_cost, b.aisle, b.shelf, m.dosage_form, m.base_price " +
                     "FROM medicine_batches b " +
                     "LEFT JOIN medicines m ON b.item_code = m.item_code " +
                     "ORDER BY b.expiry_date ASC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                batches.add(mapResultSetToBatch(rs));
            }
        }
        return batches;
    }

    public boolean updateQuantity(String batchCode, int pharmacyId, int newQuantity) throws SQLException {
        String sql = "UPDATE medicine_batches SET quantity = ? WHERE batch_code = ? AND pharmacy_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, newQuantity);
            ps.setString(2, batchCode);
            ps.setInt(3, pharmacyId);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteBatch(String batchCode, int pharmacyId) throws SQLException {
        String sql = "DELETE FROM medicine_batches WHERE batch_code = ? AND pharmacy_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, batchCode);
            ps.setInt(2, pharmacyId);
            return ps.executeUpdate() > 0;
        }
    }

    private MedicineBatch mapResultSetToBatch(ResultSet rs) throws SQLException {
        String code = rs.getString("batch_code");
        String itemCode = rs.getString("item_code");
        String itemName = rs.getString("item_name");
        String mfg = rs.getString("manufacturer");
        int pharmacyId = rs.getInt("pharmacy_id");
        int quantity = rs.getInt("quantity");
        Date mfgSqlDate = rs.getDate("mfg_date");
        Date expSqlDate = rs.getDate("expiry_date");
        double cost = rs.getDouble("purchase_cost");
        String dosageForm = rs.getString("dosage_form");
        double basePrice = rs.getDouble("base_price");
        if (rs.wasNull() || basePrice <= 0) {
            basePrice = cost;
        }

        LocalDate mfgDate = mfgSqlDate != null ? mfgSqlDate.toLocalDate() : LocalDate.now().minusMonths(6);
        LocalDate expDate = expSqlDate != null ? expSqlDate.toLocalDate() : LocalDate.now().plusMonths(6);

        MedicalItem item = MedicineDAO.reconstructMedicalItem(itemCode, itemName, mfg, dosageForm, basePrice);
        MedicineBatch batch = new MedicineBatch(code, item, pharmacyId, quantity, mfgDate, expDate, cost);
        Object aisleObj = rs.getObject("aisle");
        Object shelfObj = rs.getObject("shelf");
        if (aisleObj != null && shelfObj != null) {
            batch.setAisle(((Number) aisleObj).intValue());
            batch.setShelf(((Number) shelfObj).intValue());
        }
        return batch;
    }
}
