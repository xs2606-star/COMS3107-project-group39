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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

class GetRestaurantsByCuisineTest {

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

    private static Rating rating(String name, String zip, String cuisine) {
        return new Rating(name, zip, cuisine, "4.0", "2");
    }

    private static List<ZipCode> zipCodes() {
        return Arrays.asList(
                new ZipCode("Manhattan", "Central Harlem", "10027"),
                new ZipCode("Manhattan", "Central Harlem", "10030"),
                new ZipCode("Manhattan", "Chelsea and Clinton", "10011"),
                new ZipCode("Bronx", "Bronx Park and Fordham", "10458"));
    }

    private static List<String> names(List<RestaurantSummary> list) {
        List<String> names = new ArrayList<>();
        for (RestaurantSummary s : list) {
            names.add(s.restaurant);
        }
        return names;
    }

    @Test
    void groupsRestaurantsByNeighborhood() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza"),
                rating("UPTOWN PIZZA", "10030", "Pizza"),
                rating("CHELSEA PIZZA", "10011", "Pizza")), zipCodes());

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(2, result.size());
        assertEquals(Arrays.asList("HARLEM PIZZA", "UPTOWN PIZZA"), names(result.get("Central Harlem")));
        assertEquals(Arrays.asList("CHELSEA PIZZA"), names(result.get("Chelsea and Clinton")));
    }

    @Test
    void neighborhoodsAreSortedAlphabetically() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("CHELSEA PIZZA", "10011", "Pizza"),
                rating("HARLEM PIZZA", "10027", "Pizza"),
                rating("BRONX PIZZA", "10458", "Pizza")), zipCodes());

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("Bronx Park and Fordham", "Central Harlem", "Chelsea and Clinton"),
                new ArrayList<>(result.keySet()));
    }

    @Test
    void restaurantsInEachNeighborhoodAreSortedByName() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("ZED PIZZA", "10027", "Pizza"),
                rating("ALPHA PIZZA", "10030", "Pizza"),
                rating("mid pizza", "10027", "Pizza")), zipCodes());

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(Arrays.asList("ALPHA PIZZA", "mid pizza", "ZED PIZZA"), names(result.get("Central Harlem")));
    }

    @Test
    void cuisineIsCaseInsensitive() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza")), zipCodes());

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("  PIZZA ");

        assertEquals(Arrays.asList("HARLEM PIZZA"), names(result.get("Central Harlem")));
    }

    @Test
    void ignoresRestaurantsWithOtherCuisines() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza"),
                rating("THAI PLACE", "10027", "Thai"),
                rating("NO CUISINE", "10027", null)), zipCodes());

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(1, result.size());
        assertEquals(Arrays.asList("HARLEM PIZZA"), names(result.get("Central Harlem")));
    }

    @Test
    void skipsRestaurantsWhoseZipIsNotInAnyNeighborhood() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza"),
                rating("JERSEY PIZZA", "07030", "Pizza"),
                rating("NO ZIP PIZZA", null, "Pizza")), zipCodes());

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(1, result.size());
        assertEquals(Arrays.asList("HARLEM PIZZA"), names(result.get("Central Harlem")));
    }

    @Test
    void ignoresZipCodeRowsWithMissingFields() {
        List<ZipCode> zips = Arrays.asList(
                new ZipCode("Manhattan", null, "10027"),
                new ZipCode("Manhattan", "Chelsea and Clinton", null),
                new ZipCode("Manhattan", "Chelsea and Clinton", "10011"));
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza"),
                rating("CHELSEA PIZZA", "10011", "Pizza")), zips);

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(1, result.size());
        assertEquals(Arrays.asList("CHELSEA PIZZA"), names(result.get("Chelsea and Clinton")));
    }

    @Test
    void unknownCuisine_returnsEmptyMap() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza")), zipCodes());

        assertTrue(p.getRestaurantsByCuisine("Martian").isEmpty());
    }

    @Test
    void nullOrBlankCuisine_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), zipCodes());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine(null));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine(""));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine("   "));
    }
}
