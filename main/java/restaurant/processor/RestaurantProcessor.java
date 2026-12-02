package restaurant.processor;

import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import java.util.*;


public class RestaurantProcessor {

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        // Load each file once; unmodifiable so callers can't change our data.
        this.ratings = Collections.unmodifiableList(ratingReader.readRatings());
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }



    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    /** Finds a restaurant by name in the ratings data and joins it with its inspection. */
    public Optional<RestaurantSummary> getRestaurantInfo(String name) {
        requireNonBlank(name, "Restaurant name");
        for (Rating r : ratings) {
            if (sameText(r.restaurant, name)) {
                return Optional.of(buildSummary(r));
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            // System.out.println(z.neighborhood);
            if (sameText(z.neighborhood, neighborhood)) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }

        results.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;
    }

    /**
     * New Feature #1: restaurants in a neighborhood that serve a given cuisine,
     * in alphabetical order by restaurant name.
     */
    public List<RestaurantSummary> getRestaurantsByNeighborhoodAndCuisine(String neighborhood, String cuisine) {
        requireNonBlank(neighborhood, "Neighborhood");
        requireNonBlank(cuisine, "Cuisine");

        // getRestaurantsInNeighborhood already returns the list sorted by name
        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary s : getRestaurantsInNeighborhood(neighborhood)) {
            if (sameText(s.cuisine, cuisine)) {
                results.add(s);
            }
        }
        return results;
    }

    /**
     * New Feature #2: for each cuisine in a neighborhood, the restaurant(s) with
     * the highest review rating. Ties are all included. Restaurants whose rating
     * is missing or not a number are skipped since they can't be compared.
     * The result is ordered by cuisine, then by restaurant name.
     */
    public List<RestaurantSummary> getBestRestaurantsByCuisine(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Map<String, Double> bestRating = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, List<RestaurantSummary>> bestRestaurants = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary s : getRestaurantsInNeighborhood(neighborhood)) {
            if (s.cuisine == null || s.cuisine.isBlank() || s.rating == null) {
                continue;
            }

            double rating;
            try {
                rating = Double.parseDouble(s.rating.trim());
            } catch (NumberFormatException e) {
                continue;
            }

            String cuisine = s.cuisine.trim();
            Double best = bestRating.get(cuisine);
            if (best == null || rating > best) {
                List<RestaurantSummary> list = new ArrayList<>();
                list.add(s);
                bestRating.put(cuisine, rating);
                bestRestaurants.put(cuisine, list);
            } else if (rating == best) {
                bestRestaurants.get(cuisine).add(s);
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (List<RestaurantSummary> list : bestRestaurants.values()) {
            results.addAll(list);
        }
        return results;
    }

    /**
     * New Feature #4: restaurants in a neighborhood whose price level is less than
     * or equal to maxPriceLevel (1-4), ordered from the highest price level down.
     * Restaurants with the same price level are ordered by name. Restaurants whose
     * price level is missing or not a number are skipped since they can't be compared.
     */
    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maxPriceLevel) {
        requireNonBlank(neighborhood, "Neighborhood");
        if (maxPriceLevel < 1 || maxPriceLevel > 4) {
            throw new IllegalArgumentException("Price level must be between 1 and 4.");
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary s : getRestaurantsInNeighborhood(neighborhood)) {
            Integer level = parsePriceLevel(s.priceLevel);
            if (level != null && level <= maxPriceLevel) {
                results.add(s);
            }
        }

        // getRestaurantsInNeighborhood returns the list sorted by name, and List.sort
        // is stable, so restaurants with the same price level stay in name order.
        results.sort((a, b) -> Integer.compare(parsePriceLevel(b.priceLevel), parsePriceLevel(a.priceLevel)));
        return results;
    }

    /**
     * New Feature #6: all restaurants with the given cuisine, grouped by neighborhood.
     * The map's keys (neighborhood names) are in alphabetical order, and each list of
     * restaurants is sorted by restaurant name. Restaurants whose zip code isn't in
     * any neighborhood are skipped since they can't be grouped.
     */
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");

        Map<String, String> neighborhoodByZip = new HashMap<>();
        for (ZipCode z : zipCodes) {
            if (z.zip != null && z.neighborhood != null) {
                neighborhoodByZip.put(z.zip.trim(), z.neighborhood.trim());
            }
        }

        Map<String, List<RestaurantSummary>> results = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Rating r : ratings) {
            if (!sameText(r.cuisine, cuisine) || r.zip == null) {
                continue;
            }
            String neighborhood = neighborhoodByZip.get(r.zip.trim());
            if (neighborhood == null) {
                continue;
            }
            results.computeIfAbsent(neighborhood, k -> new ArrayList<>()).add(buildSummary(r));
        }

        for (List<RestaurantSummary> list : results.values()) {
            list.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        }
        return results;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Joins a rating with its inspection (matched by restaurant name). */
    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();//findInspection(r.restaurant);
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

        // A restaurant in ratings.csv might still be missing from inspections.csv.
        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    /** Compares two names ignoring upper/lower case and leading/trailing spaces. */
    static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    /** Returns the price level as an Integer, or null if it is missing or not a number. */
    private static Integer parsePriceLevel(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }
}
