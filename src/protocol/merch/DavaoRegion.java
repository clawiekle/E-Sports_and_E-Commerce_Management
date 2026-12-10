package protocol.merch;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Provinces of the Davao Region (Region XI) and their cities / municipalities.
 * Used by the checkout dropdowns and to re-check the choice when an order is placed.
 * Davao City is listed under Davao del Sur (it is an independent city inside that province's area).
 */
public final class DavaoRegion {
    private DavaoRegion() {}

    private static final Map<String, String[]> PLACES = new LinkedHashMap<>();

    static {
        PLACES.put("Davao de Oro", new String[]{
                "Compostela", "Laak", "Mabini", "Maco", "Maragusan", "Mawab", "Monkayo",
                "Montevista", "Nabunturan", "New Bataan", "Pantukan"});
        PLACES.put("Davao del Norte", new String[]{
                "Asuncion", "Braulio E. Dujali", "Carmen", "Island Garden City of Samal", "Kapalong",
                "New Corella", "Panabo City", "San Isidro", "Santo Tomas", "Tagum City", "Talaingod"});
        PLACES.put("Davao del Sur", new String[]{
                "Bansalan", "Davao City", "Digos City", "Hagonoy", "Kiblawan", "Magsaysay",
                "Malalag", "Matanao", "Padada", "Santa Cruz", "Sulop"});
        PLACES.put("Davao Occidental", new String[]{
                "Don Marcelino", "Jose Abad Santos", "Malita", "Santa Maria", "Sarangani"});
        PLACES.put("Davao Oriental", new String[]{
                "Baganga", "Banaybanay", "Boston", "Caraga", "Cateel", "Governor Generoso",
                "Lupon", "Manay", "Mati City", "San Isidro", "Tarragona"});
    }

    /** The five provinces, in the order shown in the dropdown. */
    public static String[] provinces() {
        return PLACES.keySet().toArray(new String[0]);
    }

    /** Cities / municipalities of one province (empty when the province is unknown). */
    public static String[] citiesOf(String province) {
        String[] cities = PLACES.get(province);
        return cities == null ? new String[0] : cities.clone();
    }

    /** True when the province is in the region and the city belongs to it. */
    public static boolean isValid(String province, String city) {
        for (String c : citiesOf(province)) {
            if (c.equals(city)) return true;
        }
        return false;
    }
}