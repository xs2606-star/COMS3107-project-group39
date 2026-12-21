# NYC Restaurant Finder

A Java command-line and GUI app for exploring New York City restaurants, built on NYC restaurant inspection data and user ratings. Team project (group 39) for Columbia COMS W3107, Clean Object-Oriented Design.

## What it does

- Look up a restaurant's inspection and rating information
- Search restaurants by neighborhood and cuisine, sorted by name (case-insensitive input)
- Show the best-rated restaurants for each cuisine in a neighborhood (ties are all shown)
- Validate user input: blank or null input is rejected, and empty results print "No restaurants found"
- A desktop GUI (`AppGUI`) on top of the same processor

## Design

- `restaurant.data`: readers for the CSV files (inspections, ratings, NYC zip codes)
- `restaurant.processor`: the query logic, written with Java streams and lambdas
- `restaurant.ui`: the menu-driven command-line interface and the GUI
- `restaurant.common`: shared types

## Tests

JUnit tests for the processor methods are in `test/java`. The CSV readers are mocked, so the tests do not depend on the data files.

## Data

`inspections.csv`, `ratings.csv` and `nyc-zip-codes.csv` are in the repository root.

## Team

Farah Song ([@xs2606-star](https://github.com/xs2606-star)) and [@GaiaGao-Dev](https://github.com/GaiaGao-Dev). Work was split by pull request; see the PR history for who built which part.
