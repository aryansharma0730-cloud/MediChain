package com.medichain.dao;

import com.medichain.model.ColdChainVaccine;
import com.medichain.model.MedicalItem;
import com.medichain.model.SyrupMedicine;
import com.medichain.model.TabletMedicine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MedicineDAOTest {

    @Test
    void resolveDosageFormShouldMatchSubclass() {
        assertEquals("TABLET", MedicineDAO.resolveDosageForm(
                new TabletMedicine("T1", "Tab", "Mfg", 10.0, 10, false)));
        assertEquals("SYRUP", MedicineDAO.resolveDosageForm(
                new SyrupMedicine("S1", "Syr", "Mfg", 12.0, 100.0, true)));
        assertEquals("VACCINE", MedicineDAO.resolveDosageForm(
                new ColdChainVaccine("V1", "Vac", "Mfg", 45.0, 2.0, 8.0)));
    }

    @Test
    void reconstructMedicalItemShouldReturnMatchingSubclass() {
        MedicalItem tablet = MedicineDAO.reconstructMedicalItem("T1", "Tab", "Mfg", "TABLET", 10.0);
        MedicalItem syrup = MedicineDAO.reconstructMedicalItem("S1", "Syr", "Mfg", "SYRUP", 12.0);
        MedicalItem vaccine = MedicineDAO.reconstructMedicalItem("V1", "Vac", "Mfg", "VACCINE", 45.0);

        assertInstanceOf(TabletMedicine.class, tablet);
        assertInstanceOf(SyrupMedicine.class, syrup);
        assertInstanceOf(ColdChainVaccine.class, vaccine);
    }
}
