<<<<<<< HEAD
package SupplierManagement;

=======

package SupplierManagement;
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import Database.DBConnection;

public class SupplierDAO {

<<<<<<< HEAD
    private Supplier map(ResultSet rs) throws SQLException {
        return new Supplier(
                rs.getInt("supplier_id"),
                rs.getString("supplier_name"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("address")
        );
    }

    public boolean addSupplier(Supplier supplier) throws SQLException {
        String sql = "INSERT INTO suppliers (supplier_name, phone, email, address, is_active) VALUES (?, ?, ?, ?, TRUE)";
=======
    public boolean addSupplier(Supplier supplier) throws SQLException {

        String sql = "INSERT INTO suppliers (supplier_name, phone, email, address) VALUES (?, ?, ?, ?)";
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, supplier.getSupplierName());
            ps.setString(2, supplier.getPhone());
            ps.setString(3, supplier.getEmail());
            ps.setString(4, supplier.getAddress());

            if (ps.executeUpdate() > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        supplier.setSupplierId(rs.getInt(1));
                        return true;
                    }
                }
            }
        }
<<<<<<< HEAD
=======

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        return false;
    }

    public Supplier getSupplierById(int id) throws SQLException {
<<<<<<< HEAD
        String sql = "SELECT * FROM suppliers WHERE supplier_id = ? AND is_active = TRUE";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
=======

        String sql = "SELECT * FROM suppliers WHERE supplier_id = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address")
                    );
                }
            }
        }

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        return null;
    }

    public List<Supplier> getAllSuppliers() throws SQLException {
<<<<<<< HEAD
        List<Supplier> suppliers = new ArrayList<>();
        String sql = "SELECT * FROM suppliers WHERE is_active = TRUE ORDER BY supplier_id";
=======

        List<Supplier> suppliers = new ArrayList<>();

        String sql = "SELECT * FROM suppliers";
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
<<<<<<< HEAD
            while (rs.next()) {
                suppliers.add(map(rs));
            }
        }
=======

            while (rs.next()) {
                suppliers.add(new Supplier(
                    rs.getInt("supplier_id"),
                    rs.getString("supplier_name"),
                    rs.getString("phone"),
                    rs.getString("email"),
                    rs.getString("address")
                ));
            }
        }

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
        return suppliers;
    }

    public boolean updateSupplier(Supplier supplier) throws SQLException {
<<<<<<< HEAD
        String sql = "UPDATE suppliers SET supplier_name=?, phone=?, email=?, address=? WHERE supplier_id=? AND is_active = TRUE";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
=======

        String sql = "UPDATE suppliers SET supplier_name=?, phone=?, email=?, address=? WHERE supplier_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            ps.setString(1, supplier.getSupplierName());
            ps.setString(2, supplier.getPhone());
            ps.setString(3, supplier.getEmail());
            ps.setString(4, supplier.getAddress());
            ps.setInt(5, supplier.getSupplierId());
<<<<<<< HEAD
=======

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            return ps.executeUpdate() > 0;
        }
    }

<<<<<<< HEAD
    /**
     * Soft-deactivates a supplier so historical purchase records remain intact.
     */
    public boolean deleteSupplier(int id) throws SQLException {
        String sql = "UPDATE suppliers SET is_active = FALSE WHERE supplier_id = ? AND is_active = TRUE";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
=======
    public boolean deleteSupplier(int id) throws SQLException {

        String sql = "DELETE FROM suppliers WHERE supplier_id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
            return ps.executeUpdate() > 0;
        }
    }

    public List<Supplier> searchSupplier(String keyword) throws SQLException {
<<<<<<< HEAD
        List<Supplier> suppliers = new ArrayList<>();
        String sql = "SELECT * FROM suppliers WHERE is_active = TRUE AND (supplier_name LIKE ? OR phone LIKE ?) ORDER BY supplier_id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    suppliers.add(map(rs));
                }
            }
        }
        return suppliers;
    }
}
=======

        List<Supplier> suppliers = new ArrayList<>();

        String sql = "SELECT * FROM suppliers WHERE supplier_name LIKE ? OR phone LIKE ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, "%" + keyword + "%");
            ps.setString(2, "%" + keyword + "%");

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    suppliers.add(new Supplier(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getString("phone"),
                        rs.getString("email"),
                        rs.getString("address")
                    ));
                }
            }
        }

        return suppliers;
    }
}
>>>>>>> bc8ca1dc6e5ab7bfe85202d12c860816048dcffd
