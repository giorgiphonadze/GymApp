@component @workload-summary
Feature: Trainer workload summary
  As gym management
  I want to see how many minutes a trainer worked in every month
  So that trainers can be paid for their work

  @positive
  Scenario: The monthly summary of a trainer is grouped by year and month
    Given the following workload updates have been applied:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 60      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-22 | 30      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-05-03 | 45      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2027-01-15 | 90      | ADD    |
    When a client requests the workload of trainer "Ann.Lee"
    Then the response status is 200
    And the response field "trainerUsername" is "Ann.Lee"
    And the response field "trainerFirstName" is "Ann"
    And the response field "trainerLastName" is "Lee"
    And the response field "isActive" is "true"
    And the summary covers the years "2026, 2027"
    And the summary reports 90 minutes for month 4 of 2026
    And the summary reports 45 minutes for month 5 of 2026
    And the summary reports 90 minutes for month 1 of 2027

  @positive
  Scenario: Deleted trainings are subtracted from the month total
    Given the following workload updates have been applied:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 60      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-11 | 45      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 60      | DELETE |
    When a client requests the workload of trainer "Ann.Lee"
    Then the response status is 200
    And the summary reports 45 minutes for month 4 of 2026

  @edge-case
  Scenario: A month without remaining minutes disappears from the summary
    Given the following workload updates have been applied:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 60      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2027-02-01 | 30      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 60      | DELETE |
    When a client requests the workload of trainer "Ann.Lee"
    Then the response status is 200
    And the summary reports no minutes for month 4 of 2026
    And the summary covers the years "2027"

  @edge-case
  Scenario: Deleting more minutes than recorded never makes the total negative
    Given the following workload updates have been applied:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 30      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-05-10 | 20      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 90      | DELETE |
    When a client requests the workload of trainer "Ann.Lee"
    Then the response status is 200
    And the summary reports no minutes for month 4 of 2026
    And the summary reports 20 minutes for month 5 of 2026

  @negative
  Scenario: A trainer without workload is not found
    When a client requests the workload of trainer "Nobody.Here"
    Then the response status is 404
    And the response body is "No workload registered for trainer Nobody.Here"

  @negative
  Scenario: Workloads cannot be changed over REST
    When a client sends a POST request to "/api/trainer-workloads/Ann.Lee"
    Then the response status is 405
    And the response body is "Method not allowed"

  @negative
  Scenario: An unknown resource is not found
    When a client sends a GET request to "/api/unknown"
    Then the response status is 404
    And the response body is "Resource not found"
