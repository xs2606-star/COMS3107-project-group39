package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class UI {
    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("No data found");
            return;
        }
        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name);
        if (inspection.isPresent()) {
            System.out.println(inspection.get());
        } else {
            System.out.println("No data found");
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("No data found");
            return;
        }
        Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name);
        if (summary.isPresent()) {
            System.out.println(summary.get());
        } else {
            System.out.println("No data found");
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("No data found");
            return;
        }
        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
        if (list.isEmpty()) {
            System.out.println("No data found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doRestaurantsByNeighborhoodAndCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        if (neighborhood.isEmpty() || cuisine.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }
        List<RestaurantSummary> list = processor.getRestaurantsByNeighborhoodAndCuisine(neighborhood, cuisine);
        if (list.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doBestRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        if (neighborhood.isEmpty()) {
            System.out.println("No restaurants found");
            return;
        }
        List<RestaurantSummary> list = processor.getBestRestaurantsByCuisine(neighborhood);
        if (list.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n4: Search by neighborhood and cuisine\n5: Best restaurants by cuisine in neighborhood\n0: Exit");
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            String option = scanner.nextLine().trim();
            if (option.equals("1")){
                doInspectionForRestaurant(scanner);
            } else if (option.equals("2")){
                doRestaurantInfo(scanner);
            } else if (option.equals("3")){
                doRestaurantsInNeighborhood(scanner);
            } else if (option.equals("4")){
                doRestaurantsByNeighborhoodAndCuisine(scanner);
            } else if (option.equals("5")){
                doBestRestaurantsByCuisine(scanner);
            } else if (option.equals("0")){
                break;
            } else {
                System.out.println("Invalid selection");
            }
        }

    }
}

