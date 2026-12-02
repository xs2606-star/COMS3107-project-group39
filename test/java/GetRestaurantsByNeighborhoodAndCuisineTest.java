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

class GetRestaurantsByNeighborhoodAndCuisineTest {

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
    void returnsOnlyRestaurantsWithThatCuisineInThatNeighborhood() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("JOE'S PIZZA", "10027", "Pizza", "4.5"),
                rating("THAI PLACE", "10027", "Thai", "4.0"),
                rating("CHELSEA PIZZA", "10011", "Pizza", "4.8")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByNeighborhoodAndCuisine("Central Harlem", "Pizza");

        assertEquals(1, result.size());
        assertEquals("JOE'S PIZZA", result.get(0).restaurant);
    }

    @Test
    void resultIsSortedByRestaurantName() {
        RestaurantProcessor p = processor(Arrays.asList(
                rating("ZED PIZZA", "10027", "Pizza", "4.0"),
                rating("ALPHA PIZZA", "10030", "Pizza", "3.0"),
                rating("mid pizza", "10027", "Pizza", "5.0")), harlemAndChelsea());

        List<RestaurantSummary> result = p.getRestaurantsByNeighborhoodAndCuisine("Central Harlem", "Pizza");

        assertEquals(3, result.size());
        assertEquals("ALPHA PIZZA", result.get(0).restaurant);
        assertEquals("mid pizza", result.get(1).restaurant);
        assertEquals("ZED PIZZA", result.get(2).restaurant);
    }

    @Test
    void ignoresCaseAndWhitespaceInBothInputs() {
        RestaurantProcessor p = processor(Collections.singletonList(
                rating("JOE'S PIZZA", "10027", "Pizza", "4.5")), harlemAndChelsea());

        assertEquals(1, p.getRestaurantsByNeighborhoodAndCuisine("  central HARLEM ", " pIZZA  ").size());
    }

    @Test
    void cuisineNotInNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(Collections.singletonList(
                rating("JOE'S PIZZA", "10027", "Pizza", "4.5")), harlemAndChelsea());

        assertTrue(p.getRestaurantsByNeighborhoodAndCuisine("Central Harlem", "Thai").isEmpty());
    }

    @Test
    void unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(Collections.singletonList(
                rating("JOE'S PIZZA", "10027", "Pizza", "4.5")), harlemAndChelsea());

        assertTrue(p.getRestaurantsByNeighborhoodAndCuisine("Nowhere", "Pizza").isEmpty());
    }

    @Test
    void nullOrBlankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), harlemAndChelsea());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByNeighborhoodAndCuisine(null, "Pizza"));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByNeighborhoodAndCuisine("  ", "Pizza"));
    }

    @Test
    void nullOrBlankCuisine_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), harlemAndChelsea());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByNeighborhoodAndCuisine("Central Harlem", null));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByNeighborhoodAndCuisine("Central Harlem", ""));
    }
}
