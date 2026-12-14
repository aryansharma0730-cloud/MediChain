package com.medichain.dao;

import com.medichain.model.TransferRequest;
import com.medichain.model.TransferStatus;
import com.medichain.model.TransferUrgency;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TransferDAO {

    public boolean insertTransferRequest(TransferRequest request) throws SQLException {
        if (request == null) return false;

        String sql = "INSERT INTO transfer_requests (from_pharmacy_id, to_pharmacy_id, batch_code, " +
                     "quantity, urgency, status, requested_at, remarks) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, request.getFromPharmacyId());
            ps.setInt(2, request.getToPharmacyId());
            ps.setString(3, request.getBatchCode());
            ps.setInt(4, request.getQuantity());
            ps.setString(5, request.getUrgency().name());
            ps.setString(6, request.getStatus().name());
            ps.setTimestamp(7, Timestamp.valueOf(request.getRequestedAt()));
            ps.setString(8, request.getRemarks());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        request.setRequestId(generatedKeys.getInt(1));
                    }
                }
                return true;
            }
            return false;
        }
    }

    public List<TransferRequest> findAllTransfers() throws SQLException {
        List<TransferRequest> list = new ArrayList<>();
        String sql = "SELECT request_id, from_pharmacy_id, to_pharmacy_id, batch_code, quantity, " +
                     "urgency, status, requested_at, remarks FROM transfer_requests ORDER BY request_id DESC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(mapResultSetToTransfer(rs));
            }
        }
        return list;
    }

    public boolean executeAtomicTransferTransaction(int fromPharmacyId, int toPharmacyId,
                                                   String batchCode, int quantity,
                                                   TransferUrgency urgency, String remarks) throws SQLException {

        String deductSql = "UPDATE medicine_batches SET quantity = quantity - ? " +
                           "WHERE batch_code = ? AND pharmacy_id = ? AND quantity >= ?";

        String logTransferSql = "INSERT INTO transfer_requests (from_pharmacy_id, to_pharmacy_id, batch_code, " +
                                "quantity, urgency, status, requested_at, remarks) " +
                                "VALUES (?, ?, ?, ?, ?, 'COMPLETED', ?, ?)";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {

                try (PreparedStatement deductPs = conn.prepareStatement(deductSql)) {
                    deductPs.setInt(1, quantity);
                    deductPs.setString(2, batchCode);
                    deductPs.setInt(3, fromPharmacyId);
                    deductPs.setInt(4, quantity);

                    int rowsDeducted = deductPs.executeUpdate();
                    if (rowsDeducted == 0) {
                        conn.rollback();
                        return false;
                    }
                }

                try (PreparedStatement logPs = conn.prepareStatement(logTransferSql)) {
                    logPs.setInt(1, fromPharmacyId);
                    logPs.setInt(2, toPharmacyId);
                    logPs.setString(3, batchCode);
                    logPs.setInt(4, quantity);
                    logPs.setString(5, urgency.name());
                    logPs.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
                    logPs.setString(7, remarks != null ? remarks : "Atomic Inter-Pharmacy Transfer");

                    logPs.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (SQLException ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    System.err.println("[Transaction Rollback Error] " + rollbackEx.getMessage());
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException resetEx) {
                    System.err.println("[AutoCommit Reset Error] " + resetEx.getMessage());
                }
            }
        }
    }

    private TransferRequest mapResultSetToTransfer(ResultSet rs) throws SQLException {
        int id = rs.getInt("request_id");
        int fromId = rs.getInt("from_pharmacy_id");
        int toId = rs.getInt("to_pharmacy_id");
        String code = rs.getString("batch_code");
        int qty = rs.getInt("quantity");
        String urgencyStr = rs.getString("urgency");
        String statusStr = rs.getString("status");
        Timestamp ts = rs.getTimestamp("requested_at");
        String rem = rs.getString("remarks");

        TransferUrgency urgency = TransferUrgency.ROUTINE;
        try {
            if (urgencyStr != null) urgency = TransferUrgency.valueOf(urgencyStr);
        } catch (IllegalArgumentException ignored) {}

        TransferStatus status = TransferStatus.PENDING;
        try {
            if (statusStr != null) status = TransferStatus.valueOf(statusStr);
        } catch (IllegalArgumentException ignored) {}

        LocalDateTime reqTime = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();

        return new TransferRequest(id, fromId, toId, code, qty, urgency, status, reqTime, rem);
    }
}
