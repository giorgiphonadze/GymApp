@integration @workload-sync
Feature: Trainer workload synchronisation between gym-crm and trainer-workload-service
  As gym management
  I want every training booked or removed in gym-crm to be reflected by the trainer workload service
  So that the monthly workload reports are always correct

  Background:
    Given a trainer "tom" named "Tom" "Hardy" specialized in "YOGA" is registered in gym-crm
    And a trainee "alice" named "Alice" "Walker" is registered in gym-crm

  @training-added @positive
  Scenario: A booked training is added to the trainer workload
    When "alice" books a training with "tom" on "2026-04-10" lasting 60 minutes
    Then gym-crm accepts the request
    And the workload service eventually reports 60 minutes for "tom" in month 4 of 2026
    And the workload service shows "tom" as "Tom" "Hardy" with active status true

  @training-added @positive
  Scenario: Trainings are summed per month and year
    When "alice" books the following trainings with "tom":
      | date       | minutes |
      | 2026-04-10 | 60      |
      | 2026-04-25 | 30      |
      | 2026-05-02 | 45      |
      | 2027-01-15 | 90      |
    Then the workload service eventually reports 90 minutes for "tom" in month 4 of 2026
    And the workload service eventually reports 45 minutes for "tom" in month 5 of 2026
    And the workload service eventually reports 90 minutes for "tom" in month 1 of 2027

  @training-added @positive
  Scenario: Trainings of different trainees with the same trainer are combined
    Given a trainee "bob" named "Bob" "Stone" is registered in gym-crm
    When "alice" books a training with "tom" on "2026-06-01" lasting 60 minutes
    And "bob" books a training with "tom" on "2026-06-15" lasting 40 minutes
    Then the workload service eventually reports 100 minutes for "tom" in month 6 of 2026

  @trainee-deleted @positive
  Scenario: Deleting a trainee removes the trainings from the trainer workload
    Given a trainee "bob" named "Bob" "Stone" is registered in gym-crm
    And "alice" booked a training with "tom" on "2026-04-10" lasting 60 minutes
    And "bob" booked a training with "tom" on "2026-04-12" lasting 30 minutes
    And the workload service eventually reports 90 minutes for "tom" in month 4 of 2026
    When "alice" deletes the trainee profile in gym-crm
    Then gym-crm accepts the request
    And the workload service eventually reports 30 minutes for "tom" in month 4 of 2026

  @trainee-deleted @positive @edge-case
  Scenario: Deleting a trainee without trainings leaves the trainer workload unchanged
    Given a trainee "bob" named "Bob" "Stone" is registered in gym-crm
    And "alice" booked a training with "tom" on "2026-04-10" lasting 60 minutes
    And the workload service eventually reports 60 minutes for "tom" in month 4 of 2026
    When "bob" deletes the trainee profile in gym-crm
    Then gym-crm accepts the request
    And the workload service still reports 60 minutes for "tom" in month 4 of 2026

  @trainer-status @positive
  Scenario: A trainer status change reaches the workload service with the next training
    Given "alice" booked a training with "tom" on "2026-04-10" lasting 60 minutes
    And the workload service eventually reports 60 minutes for "tom" in month 4 of 2026
    When "tom" deactivates the trainer profile in gym-crm
    And "alice" books a training with "tom" on "2026-04-20" lasting 30 minutes
    Then the workload service eventually reports 90 minutes for "tom" in month 4 of 2026
    And the workload service shows "tom" as "Tom" "Hardy" with active status false

  @search @positive
  Scenario: A trainer registered in gym-crm can be found by name in the workload service
    When "alice" books a training with "tom" on "2026-04-10" lasting 60 minutes
    Then the workload service eventually finds "tom" when searching for "Tom" "Hardy"

  @training-rejected @negative
  Scenario Outline: A training rejected by gym-crm never reaches the workload service
    When "alice" books a training with "tom" on "2026-04-10" lasting <minutes> minutes
    Then gym-crm rejects the request with status 400
    And the workload service has no workload for "tom"

    Examples:
      | minutes |
      | 0       |
      | -15     |

  @training-rejected @negative @permissions
  Scenario: A training booked with a trainer token is rejected and the workload is unchanged
    Given "alice" booked a training with "tom" on "2026-04-10" lasting 60 minutes
    And the workload service eventually reports 60 minutes for "tom" in month 4 of 2026
    When "tom" tries to book a training for "alice" with "tom" on "2026-04-11" lasting 30 minutes
    Then gym-crm rejects the request with status 403
    And the workload service still reports 60 minutes for "tom" in month 4 of 2026

  @training-rejected @negative @permissions
  Scenario: A training booked on behalf of another trainee is rejected
    Given a trainee "bob" named "Bob" "Stone" is registered in gym-crm
    When "bob" tries to book a training for "alice" with "tom" on "2026-04-11" lasting 30 minutes
    Then gym-crm rejects the request with status 403
    And the workload service has no workload for "tom"

  @training-rejected @negative @permissions
  Scenario: An anonymous training booking is rejected and nothing reaches the workload service
    When an anonymous client books a training for "alice" with "tom" on "2026-04-10" lasting 60 minutes
    Then gym-crm rejects the request with status 401
    And the workload service has no workload for "tom"
