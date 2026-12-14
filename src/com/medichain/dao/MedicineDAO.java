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
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MedicineDAO {

    public boolean insertMedicine(MedicalItem item) throws SQLException {
        if (item == null) return false;

        String sql = "INSERT INTO medicines (item_code, item_name, manufacturer, dosage_form, base_price, " +
                     "tablets_per_strip, moisture_sensitive, volume_ml, requires_shaking, " +
                     "min_temp_celsius, max_temp_celsius) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getItemCode());
            ps.setString(2, item.getItemName());
            ps.setString(3, item.getManufacturer());
            ps.setString(4, resolveDosageForm(item));
            ps.setDouble(5, item.getBasePrice());
            bindSubclassFields(ps, item, 6);

            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateMedicine(MedicalItem item) throws SQLException {
        if (item == null) return false;

        String sql = "UPDATE medicines SET item_name = ?, manufacturer = ?, dosage_form = ?, base_price = ?, " +
                     "tablets_per_strip = ?, moisture_sensitive = ?, volume_ml = ?, requires_shaking = ?, " +
                     "min_temp_celsius = ?, max_temp_celsius = ? WHERE item_code = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, item.getItemName());
            ps.setString(2, item.getManufacturer());
            ps.setString(3, resolveDosageForm(item));
            ps.setDouble(4, item.getBasePrice());
            bindSubclassFields(ps, item, 5);
            ps.setString(11, item.getItemCode());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteMedicine(String itemCode) throws SQLException {
        if (itemCode == null) return false;
        String sql = "DELETE FROM medicines WHERE item_code = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemCode);
            return ps.executeUpdate() > 0;
        }
    }

    private void bindSubclassFields(PreparedStatement ps, MedicalItem item, int startIdx) throws SQLException {
        if (item instanceof TabletMedicine t) {
            ps.setInt(startIdx, t.getTabletsPerStrip());
            ps.setBoolean(startIdx + 1, t.isMoistureSensitive());
            ps.setNull(startIdx + 2, Types.DOUBLE);
            ps.setNull(startIdx + 3, Types.BOOLEAN);
            ps.setNull(startIdx + 4, Types.DOUBLE);
            ps.setNull(startIdx + 5, Types.DOUBLE);
        } else if (item instanceof SyrupMedicine s) {
            ps.setNull(startIdx, Types.INTEGER);
            ps.setNull(startIdx + 1, Types.BOOLEAN);
            ps.setDouble(startIdx + 2, s.getVolumeMl());
            ps.setBoolean(startIdx + 3, s.isRequiresShaking());
            ps.setNull(startIdx + 4, Types.DOUBLE);
            ps.setNull(startIdx + 5, Types.DOUBLE);
        } else if (item instanceof ColdChainVaccine v) {
            ps.setNull(startIdx, Types.INTEGER);
            ps.setNull(startIdx + 1, Types.BOOLEAN);
            ps.setNull(startIdx + 2, Types.DOUBLE);
            ps.setNull(startIdx + 3, Types.BOOLEAN);
            ps.setDouble(startIdx + 4, v.getMinTempCelsius());
            ps.setDouble(startIdx + 5, v.getMaxTempCelsius());
        } else {
            ps.setNull(startIdx, Types.INTEGER);
            ps.setNull(startIdx + 1, Types.BOOLEAN);
            ps.setNull(startIdx + 2, Types.DOUBLE);
            ps.setNull(startIdx + 3, Types.BOOLEAN);
            ps.setNull(startIdx + 4, Types.DOUBLE);
            ps.setNull(startIdx + 5, Types.DOUBLE);
        }
    }

    public List<MedicalItem> findAllMedicines() throws SQLException {
        List<MedicalItem> medicines = new ArrayList<>();
        String sql = "SELECT item_code, item_name, manufacturer, dosage_form, base_price, " +
                     "tablets_per_strip, moisture_sensitive, volume_ml, requires_shaking, " +
                     "min_temp_celsius, max_temp_celsius " +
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
        String sql = "SELECT item_code, item_name, manufacturer, dosage_form, base_price, " +
                     "tablets_per_strip, moisture_sensitive, volume_ml, requires_shaking, " +
                     "min_temp_celsius, max_temp_celsius " +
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
        String itemCode = rs.getString("item_code");
        String itemName = rs.getString("item_name");
        String manufacturer = rs.getString("manufacturer");
        String dosageForm = rs.getString("dosage_form");
        double basePrice = rs.getDouble("base_price");
        String form = dosageForm != null ? dosageForm.trim().toUpperCase() : "TABLET";

        return switch (form) {
            case "SYRUP" -> {
                double vol = rs.getObject("volume_ml") != null ? rs.getDouble("volume_ml") : 100.0;
                boolean shake = rs.getObject("requires_shaking") != null ? rs.getBoolean("requires_shaking") : true;
                yield new SyrupMedicine(itemCode, itemName, manufacturer, basePrice, vol, shake);
            }
            case "VACCINE" -> {
                double minT = rs.getObject("min_temp_celsius") != null ? rs.getDouble("min_temp_celsius") : 2.0;
                double maxT = rs.getObject("max_temp_celsius") != null ? rs.getDouble("max_temp_celsius") : 8.0;
                yield new ColdChainVaccine(itemCode, itemName, manufacturer, basePrice, minT, maxT);
            }
            default -> {
                int strips = rs.getObject("tablets_per_strip") != null ? rs.getInt("tablets_per_strip") : 10;
                boolean moisture = rs.getObject("moisture_sensitive") != null ? rs.getBoolean("moisture_sensitive") : false;
                yield new TabletMedicine(itemCode, itemName, manufacturer, basePrice, strips, moisture);
            }
        };
    }
}
