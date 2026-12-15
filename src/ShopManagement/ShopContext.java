
package ShopManagement;

public class ShopContext {

    private static Integer currentShopId;

    public static void setShopId(int shopId) {
        if (shopId <= 0) {
            throw new IllegalArgumentException("Invalid shop ID");
        }

        currentShopId = shopId;
    }

    public static int getShopId() {
        if (currentShopId == null) {
            throw new IllegalStateException(
                "Please select a shop first."
            );
        }

        return currentShopId;
    }

    public static void clear() {
        currentShopId = null;
    }
}
