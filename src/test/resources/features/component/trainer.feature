@component @trainer
Feature: Trainer profile management
  As a trainer
  I want to register and manage my profile and see my trainings
  So that I can plan my work with trainees

  @trainer-register @positive
  Scenario: A new trainer registers
    When a new trainer registers with:
      | firstName      | Serena   |
      | lastName       | Williams |
      | specialization | CARDIO   |
    Then the response status is 201
    And the response field "username" starts with "Serena.Williams"
    And the response contains a generated password of 10 characters
    And the response field "tokenType" is "Bearer"

  @trainer-register @negative
  Scenario Outline: Registration with an invalid specialization is rejected
    When a new trainer registers with:
      | firstName      | Serena           |
      | lastName       | Williams         |
      | specialization | <specialization> |
    Then the response status is 400
    And the response body contains "<message>"

    Examples:
      | specialization | message                   |
      |                | Specialization is required |
      | DANCE          | Malformed request         |

  @trainer-register @negative
  Scenario: Registration without a last name is rejected
    When a new trainer registers with:
      | firstName      | Serena |
      | specialization | CARDIO |
    Then the response status is 400
    And the response field "lastName" is "Last name is required"

  @trainer-profile @positive
  Scenario: A trainer views the own profile with the assigned trainees
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has the trainers "tom" assigned
    When "tom" requests the trainer profile of "tom"
    Then the response status is 200
    And the response field "firstName" is "Tom"
    And the response field "specialization" is "YOGA"
    And the response field "active" is "true"
    And the response field "trainees" contains 1 item
    And the response field "trainees[0].username" is the username of "alice"

  @trainer-profile @negative @permissions
  Scenario: A trainer cannot read the profile of another trainer
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainer "kate" named "Kate" "Moss" specialized in "BOXING"
    When "tom" requests the trainer profile of "kate"
    Then the response status is 403

  @trainer-update @positive
  Scenario: A trainer updates the own profile
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    When "tom" updates the trainer profile with:
      | firstName | Thomas |
      | lastName  | Hardy  |
      | isActive  | true   |
    Then the response status is 200
    And the response field "firstName" is "Thomas"
    And the response field "specialization" is "YOGA"

  @trainer-update @negative
  Scenario: A trainer profile update without a first name fails validation
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    When "tom" updates the trainer profile with:
      | lastName | Hardy |
      | isActive | true  |
    Then the response status is 400
    And the response field "firstName" is "First name is required"

  @trainer-trainings @positive
  Scenario Outline: A trainer filters the own trainings
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    And a registered trainee "bob" named "Bob" "Stone"
    And "alice" has a training with "tom" on "2026-05-04" lasting 30 minutes
    And "bob" has a training with "tom" on "2026-06-08" lasting 90 minutes
    When "tom" requests the trainer trainings with filters:
      | <filter> | <value> |
    Then the response status is 200
    And the response contains <count> items

    Examples:
      | filter      | value      | count |
      | traineeName | Bob        | 1     |
      | traineeName | Nobody     | 0     |
      | periodFrom  | 2026-06-01 | 1     |
      | periodTo    | 2026-06-30 | 2     |

  @trainer-trainings @positive
  Scenario: A trainer sees the details of the own trainings
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has a training with "tom" on "2026-05-04" lasting 30 minutes
    When "tom" requests the trainer trainings
    Then the response status is 200
    And the response field "[0].traineeName" is "Alice Walker"
    And the response field "[0].trainingDuration" is "30"
    And the response field "[0].trainingDate" is "2026-05-04"

  @trainer-trainings @negative @permissions
  Scenario: A trainee cannot list the trainings of a trainer
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    When "alice" sends a GET request to "/trainers/{tom}/trainings"
    Then the response status is 403

  @trainer-activation @positive
  Scenario: A trainer deactivates the profile
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    When "tom" sets the trainer active status to false
    Then the response status is 200
    When "tom" requests the trainer profile of "tom"
    Then the response field "active" is "false"

  @trainer-activation @negative
  Scenario: Deactivating an inactive trainer is rejected
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And "tom" sets the trainer active status to false
    When "tom" sets the trainer active status to false
    Then the response status is 409
    And the response body is "Trainer is already inactive"
