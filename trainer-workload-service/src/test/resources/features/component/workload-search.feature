@component @workload-search
Feature: Searching trainer workloads by name
  As gym management
  I want to find the workload of trainers by their first and last name
  So that I do not need to know their usernames

  Background:
    Given the following workload updates have been applied:
      | trainer  | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee  | Ann       | Lee      | true   | 2026-04-10 | 60      | ADD    |
      | Ann.Lee1 | Ann       | Lee      | false  | 2026-04-12 | 30      | ADD    |
      | Bob.Ray  | Bob       | Ray      | true   | 2026-04-15 | 45      | ADD    |

  @positive
  Scenario: All trainers with the given name are returned
    When a client searches workloads by first name "Ann" and last name "Lee"
    Then the response status is 200
    And the search returns the trainers "Ann.Lee, Ann.Lee1"

  @positive @edge-case
  Scenario Outline: A search without matches returns an empty list
    When a client searches workloads by first name "<firstName>" and last name "<lastName>"
    Then the response status is 200
    And the search returns the trainers ""

    Examples:
      | firstName | lastName |
      | Ann       | Ray      |
      | ann       | lee      |
      | Nobody    | Here     |

  @negative
  Scenario: A search without the last name is rejected
    When a client searches workloads by first name "Ann" only
    Then the response status is 400
    And the response body is "Malformed request"

  @negative
  Scenario Outline: A search with a blank name is rejected
    When a client searches workloads by first name "<firstName>" and last name "<lastName>"
    Then the response status is 400
    And the response body is "Malformed request"

    Examples:
      | firstName | lastName |
      |           | Lee      |
      | Ann       |          |
