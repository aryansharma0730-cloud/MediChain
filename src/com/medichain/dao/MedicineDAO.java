package com.medichain.dao;

import com.medichain.model.ColdChainVaccine;
import com.medichain.model.MedicalItem;
import com.medichain.model.SyrupMedicine;
import com.medichain.model.TabletMedicine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MedicineDAO {

    public boolean insertMedicine(MedicalItem item) throws SQLException {
        if (item == null) return false;

        String sql = "INSERT INTO medicines (item_code, item_name, manufacturer, dosage_form, base_price) " +
                     "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getItemCode());
            ps.setString(2, item.getItemName());
            ps.setString(3, item.getManufacturer());
            ps.setString(4, resolveDosageForm(item));
            ps.setDouble(5, item.getBasePrice());

            return ps.executeUpdate() > 0;
        }
    }

    public List<MedicalItem> findAllMedicines() throws SQLException {
        List<MedicalItem> medicines = new ArrayList<>();
        String sql = "SELECT item_code, item_name, manufacturer, dosage_form, base_price " +
                     "FROM medicines ORDER BY item_code ASC";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                medicines.add(mapResultSetToMedicalItem(rs));
            }
        }
        return medicines;
    }

    public Optional<MedicalItem> findByItemCode(String itemCode) throws SQLException {
        if (itemCode == null) return Optional.empty();
        String sql = "SELECT item_code, item_name, manufacturer, dosage_form, base_price " +
                     "FROM medicines WHERE item_code = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, itemCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResultSetToMedicalItem(rs));
                }
            }
        }
        return Optional.empty();
    }

    public static String resolveDosageForm(MedicalItem item) {
        if (item instanceof SyrupMedicine) {
            return "SYRUP";
        } else if (item instanceof ColdChainVaccine) {
            return "VACCINE";
        }
        return "TABLET";
    }

    public static MedicalItem reconstructMedicalItem(String itemCode, String itemName,
                                                     String manufacturer, String dosageForm,
                                                     double basePrice) {
        String form = dosageForm != null ? dosageForm.trim().toUpperCase() : "TABLET";
        return switch (form) {
            case "SYRUP" -> new SyrupMedicine(itemCode, itemName, manufacturer, basePrice, 100.0, true);
            case "VACCINE" -> new ColdChainVaccine(itemCode, itemName, manufacturer, basePrice, 2.0, 8.0);
            default -> new TabletMedicine(itemCode, itemName, manufacturer, basePrice, 10, false);
        };
    }

    private MedicalItem mapResultSetToMedicalItem(ResultSet rs) throws SQLException {
        return reconstructMedicalItem(
                rs.getString("item_code"),
                rs.getString("item_name"),
                rs.getString("manufacturer"),
                rs.getString("dosage_form"),
                rs.getDouble("base_price")
        );
    }
}
