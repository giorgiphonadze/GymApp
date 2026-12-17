@component @training
Feature: Trainings
  As a trainee
  I want to book trainings with my trainers
  So that my trainings are recorded and the trainer workload is kept up to date

  Background:
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"

  @training-add @positive @workload
  Scenario: A trainee adds a training and the trainer workload service is notified
    When "alice" adds a training "Morning Yoga" with "tom" on "2026-04-01" lasting 45 minutes
    Then the response status is 200
    And an ADD workload message for trainer "tom" is published with 45 minutes on "2026-04-01"
    And the workload message names the trainer "Tom" "Hardy" with active status true
    When "alice" requests the trainee trainings
    Then the response contains 1 item
    And the response field "[0].trainingName" is "Morning Yoga"
    And the response field "[0].trainingType" is "YOGA"
    And the response field "[0].trainerName" is "Tom Hardy"

  @training-add @positive @workload @edge-case
  Scenario: The workload message reports an inactive trainer
    Given "tom" sets the trainer active status to false
    When "alice" adds a training "Late Yoga" with "tom" on "2026-04-02" lasting 30 minutes
    Then the response status is 200
    And an ADD workload message for trainer "tom" is published with 30 minutes on "2026-04-02"
    And the workload message names the trainer "Tom" "Hardy" with active status false

  @training-add @negative @workload
  Scenario Outline: An invalid training is rejected and nothing is sent to the workload service
    When "alice" adds a training "<name>" with "<trainer>" on "2026-04-01" lasting <minutes> minutes
    Then the response status is 400
    And the response body contains "<message>"
    And no workload message is published for trainer "<trainer>"

    Examples:
      | name    | trainer | minutes | message                            |
      | Yoga    | ghost   | 45      | Trainer not found                  |
      | Yoga    | tom     | 0       | Training duration must be positive |
      | Yoga    | tom     | -30     | Training duration must be positive |
      | [blank] | tom     | 45      | Training name is required          |

  @training-add @negative
  Scenario: A training with a malformed body is rejected
    When "alice" sends a POST request to "/trainings" with body "{not json"
    Then the response status is 400
    And the response body is "Malformed request"

  @training-add @negative @permissions @workload
  Scenario: A trainee cannot add a training on behalf of another trainee
    Given a registered trainee "bob" named "Bob" "Stone"
    When "alice" adds a training for "bob" with "tom" on "2026-04-01" lasting 45 minutes
    Then the response status is 403
    And no workload message is published for trainer "tom"

  @training-add @negative @permissions @workload
  Scenario: A trainer cannot add trainings
    When "tom" adds a training for "alice" with "tom" on "2026-04-01" lasting 45 minutes
    Then the response status is 403
    And the response body is "Access denied: this resource requires a trainee token, but a trainer token was provided"
    And no workload message is published for trainer "tom"

  @training-types @positive
  Scenario: An authenticated member lists the training types
    When "tom" requests the training types
    Then the response status is 200
    And the response contains 7 items
    And the response field "[0].trainingType" is "Yoga"
    And the response field "[0].trainingTypeId" is "1"
