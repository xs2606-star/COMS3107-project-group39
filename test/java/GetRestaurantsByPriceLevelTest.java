import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

class GetRestaurantsByPriceLevelTest {

    // Builds a RestaurantProcessor whose three readers are mock objects that
    // return the given lists instead of reading files.
    private static RestaurantProcessor processor(List<Rating> ratings, List<ZipCode> zipCodes) {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return zipCodes;
            }
        };
        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }

    private static Rating rating(String name, String zip, String priceLevel) {
        return new Rating(name, zip, "Pizza", "4.0", priceLevel);
    }

    private static List<ZipCode> harlemAndChelsea() {
        return Arrays.asList(
                new ZipCode("Manhattan", "Central Harlem", "10027"),
                new ZipCode("Manhattan", "Central Harlem", "10030"),
                new ZipCode("Manhattan", "Chelsea", "10011"));
    }

    @Test
    void excludesRestaurantsAboveThePriceLevel() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("CHEAP EATS", "10027", "1"),
                rating("FANCY PLACE", "10027", "4")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 2);

        assertEquals(1, result.size());
        assertEquals("CHEAP EATS", result.get(0).restaurant);
    }

    @Test
    void includesRestaurantsEqualToThePriceLevel() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("MID PLACE", "10027", "3")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 3);

        assertEquals(1, result.size());
        assertEquals("MID PLACE", result.get(0).restaurant);
    }

    @Test
    void resultIsSortedByPriceLevelDescending() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("ONE", "10027", "1"),
                rating("FOUR", "10030", "4"),
                rating("TWO", "10027", "2"),
                rating("THREE", "10027", "3")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 4);

        assertEquals(4, result.size());
        assertEquals("FOUR", result.get(0).restaurant);
        assertEquals("THREE", result.get(1).restaurant);
        assertEquals("TWO", result.get(2).restaurant);
        assertEquals("ONE", result.get(3).restaurant);
    }

    @Test
    void samePriceLevel_isSortedByRestaurantName() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("ZED PIZZA", "10027", "2"),
                rating("ALPHA PIZZA", "10030", "2"),
                rating("mid pizza", "10027", "2")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 2);

        assertEquals(3, result.size());
        assertEquals("ALPHA PIZZA", result.get(0).restaurant);
        assertEquals("mid pizza", result.get(1).restaurant);
        assertEquals("ZED PIZZA", result.get(2).restaurant);
    }

    @Test
    void ignoresRestaurantsOutsideTheNeighborhood() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "1"),
                rating("CHELSEA PIZZA", "10011", "1")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 4);

        assertEquals(1, result.size());
        assertEquals("HARLEM PIZZA", result.get(0).restaurant);
    }

    @Test
    void neighborhoodIsCaseInsensitive() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "1")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("  CENTRAL harlem ", 1);

        assertEquals(1, result.size());
        assertEquals("HARLEM PIZZA", result.get(0).restaurant);
    }

    @Test
    void skipsRestaurantsWithMissingOrNonNumericPriceLevel() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("NO PRICE", "10027", null),
                rating("BLANK PRICE", "10027", ""),
                rating("BAD DATA", "10027", "Fruit Salads\""),
                rating("REAL PIZZA", "10027", " 2 ")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 4);

        assertEquals(1, result.size());
        assertEquals("REAL PIZZA", result.get(0).restaurant);
    }

    @Test
    void noRestaurantsAtOrBelowThePriceLevel_returnsEmptyList() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("FANCY PLACE", "10027", "4")), harlemAndChelsea());

        assertTrue(p.getRestaurantsByPriceLevel("Central Harlem", 3).isEmpty());
    }

    @Test
    void unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "1")), harlemAndChelsea());

        assertTrue(p.getRestaurantsByPriceLevel("Atlantis", 4).isEmpty());
    }

    @Test
    void nullOrBlankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), harlemAndChelsea());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel(null, 2));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("", 2));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("   ", 2));
    }

    @Test
    void priceLevelBelowOne_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), harlemAndChelsea());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("Central Harlem", 0));
    }

    @Test
    void priceLevelAboveFour_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), harlemAndChelsea());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("Central Harlem", 5));
    }
}
