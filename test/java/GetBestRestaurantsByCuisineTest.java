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

class GetBestRestaurantsByCuisineTest {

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

    private static Rating rating(String name, String zip, String cuisine, String rating) {
        return new Rating(name, zip, cuisine, rating, "2");
    }

    private static List<ZipCode> harlemAndChelsea() {
        return Arrays.asList(
                new ZipCode("Manhattan", "Central Harlem", "10027"),
                new ZipCode("Manhattan", "Central Harlem", "10030"),
                new ZipCode("Manhattan", "Chelsea", "10011"));
    }

    @Test
    void returnsHighestRatedRestaurantForEachCuisine() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("GOOD PIZZA", "10027", "Pizza", "4.5"),
                rating("OK PIZZA", "10030", "Pizza", "3.9"),
                rating("THAI ONE", "10027", "Thai", "4.0"),
                rating("THAI TWO", "10027", "Thai", "4.2")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getBestRestaurantsByCuisine("Central Harlem");

        assertEquals(2, result.size());
        assertEquals("GOOD PIZZA", result.get(0).restaurant);   // Pizza comes before Thai
        assertEquals("THAI TWO", result.get(1).restaurant);
    }

    @Test
    void tieForHighestRating_returnsAllOfThem() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("B PIZZA", "10027", "Pizza", "4.5"),
                rating("A PIZZA", "10030", "Pizza", "4.5"),
                rating("C PIZZA", "10027", "Pizza", "4.0")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getBestRestaurantsByCuisine("Central Harlem");

        assertEquals(2, result.size());
        assertEquals("A PIZZA", result.get(0).restaurant);
        assertEquals("B PIZZA", result.get(1).restaurant);
    }

    @Test
    void laterRestaurantWithHigherRatingReplacesEarlierOne() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("A PIZZA", "10027", "Pizza", "3.0"),
                rating("B PIZZA", "10027", "Pizza", "4.9")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getBestRestaurantsByCuisine("Central Harlem");

        assertEquals(1, result.size());
        assertEquals("B PIZZA", result.get(0).restaurant);
    }

    @Test
    void sameCuisineInDifferentCase_isTreatedAsOneCuisine() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("A PIZZA", "10027", "Pizza", "3.0"),
                rating("B PIZZA", "10027", " PIZZA ", "4.0")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getBestRestaurantsByCuisine("Central Harlem");

        assertEquals(1, result.size());
        assertEquals("B PIZZA", result.get(0).restaurant);
    }

    @Test
    void ignoresRestaurantsOutsideTheNeighborhood() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("HARLEM PIZZA", "10027", "Pizza", "3.0"),
                rating("CHELSEA PIZZA", "10011", "Pizza", "5.0")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getBestRestaurantsByCuisine("central harlem");

        assertEquals(1, result.size());
        assertEquals("HARLEM PIZZA", result.get(0).restaurant);
    }

    @Test
    void skipsRestaurantsWhoseRatingIsNotANumber() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("BAD DATA PIZZA", "10027", "Pizza", "Smoothies"),
                rating("BLANK PIZZA", "10027", "Pizza", ""),
                rating("REAL PIZZA", "10027", "Pizza", "2.0")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getBestRestaurantsByCuisine("Central Harlem");

        assertEquals(1, result.size());
        assertEquals("REAL PIZZA", result.get(0).restaurant);
    }

    @Test
    void skipsRestaurantsWithMissingCuisineOrRating() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("NO CUISINE", "10027", null, "5.0"),
                rating("BLANK CUISINE", "10027", "  ", "5.0"),
                rating("NO RATING", "10027", "Pizza", null)), harlemAndChelsea());

        assertTrue(p.getBestRestaurantsByCuisine("Central Harlem").isEmpty());
    }

    @Test
    void unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(Collections.singletonList(
                rating("JOE'S PIZZA", "10027", "Pizza", "4.5")), harlemAndChelsea());

        assertTrue(p.getBestRestaurantsByCuisine("Nowhere").isEmpty());
    }

    @Test
    void nullOrBlankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), harlemAndChelsea());

        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine(null));
        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine(""));
        assertThrows(IllegalArgumentException.class, () -> p.getBestRestaurantsByCuisine("   "));
    }
}
