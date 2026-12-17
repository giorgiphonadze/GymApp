@component @trainee
Feature: Trainee profile management
  As a trainee
  I want to register and manage my profile, my trainers and my trainings
  So that I can organise my training at the gym

  @trainee-register @positive
  Scenario: A new trainee registers with full details
    When a new trainee registers with:
      | firstName   | Grace      |
      | lastName    | Hopper     |
      | dateOfBirth | 1990-12-09 |
      | address     | Main St 1  |
    Then the response status is 201
    And the response field "username" starts with "Grace.Hopper"
    And the response contains a generated password of 10 characters
    And the response field "tokenType" is "Bearer"

  @trainee-register @positive @edge-case
  Scenario: Trainees with the same name get unique usernames
    Given a registered trainee "first" named "Ada" "Lovelace"
    When a new trainee registers with:
      | firstName | Ada      |
      | lastName  | Lovelace |
    Then the response status is 201
    And the response field "username" starts with "Ada.Lovelace"
    And the response username differs from the username of "first"

  @trainee-register @negative
  Scenario Outline: Registration without a required name is rejected
    When a new trainee registers with:
      | firstName | <firstName> |
      | lastName  | <lastName>  |
    Then the response status is 400
    And the response field "<field>" is "<message>"

    Examples:
      | firstName | lastName | field     | message                |
      |           | Hopper   | firstName | First name is required |
      | [blank]   | Hopper   | firstName | First name is required |
      | Grace     |          | lastName  | Last name is required  |
      | Grace     | [blank]  | lastName  | Last name is required  |

  @trainee-register @negative @edge-case
  Scenario: Registration with an invalid date of birth is rejected
    When a new trainee registers with:
      | firstName   | Grace      |
      | lastName    | Hopper     |
      | dateOfBirth | 1990-13-45 |
    Then the response status is 400
    And the response body is "Malformed request"

  @trainee-register @negative
  Scenario: Registration with a malformed body is rejected
    When an anonymous client sends a POST request to "/trainees" with body "{not json"
    Then the response status is 400
    And the response body is "Malformed request"

  @trainee-profile @positive
  Scenario: A trainee views the own profile
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" requests the trainee profile of "alice"
    Then the response status is 200
    And the response field "username" is the username of "alice"
    And the response field "firstName" is "Alice"
    And the response field "lastName" is "Walker"
    And the response field "active" is "true"
    And the response field "trainers" contains 0 items

  @trainee-update @positive
  Scenario: A trainee updates the own profile
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" updates the trainee profile with:
      | firstName   | Alicia     |
      | lastName    | Walker     |
      | dateOfBirth | 1995-05-05 |
      | address     | New Street |
      | isActive    | true       |
    Then the response status is 200
    And the response field "firstName" is "Alicia"
    When "alice" requests the trainee profile of "alice"
    Then the response field "address" is "New Street"
    And the response field "dateOfBirth" is "1995-05-05"

  @trainee-update @negative
  Scenario Outline: An incomplete profile update fails validation
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" updates the trainee profile with:
      | firstName | <firstName> |
      | lastName  | Walker      |
      | isActive  | <isActive>  |
    Then the response status is 400
    And the response field "<field>" is "<message>"

    Examples:
      | firstName | isActive | field     | message                |
      | Alicia    |          | isActive  | Is Active is required  |
      | [blank]   | true     | firstName | First name is required |

  @trainee-delete @positive
  Scenario: A trainee deletes the own profile
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" deletes the trainee profile of "alice"
    Then the response status is 200
    And "alice" cannot log in with the registered password

  @trainee-delete @positive @workload
  Scenario: Deleting a trainee withdraws the trainings from the trainer workload
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has a training with "tom" on "2026-03-10" lasting 60 minutes
    When "alice" deletes the trainee profile of "alice"
    Then the response status is 200
    And a DELETE workload message for trainer "tom" is published with 60 minutes on "2026-03-10"

  @trainee-delete @positive @workload @edge-case
  Scenario: Deleting a trainee without trainings sends nothing to the workload service
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has the trainers "tom" assigned
    When "alice" deletes the trainee profile of "alice"
    Then the response status is 200
    And no workload message is published for trainer "tom"

  @trainee-delete @negative @permissions
  Scenario: A trainee cannot delete another trainee
    Given a registered trainee "alice" named "Alice" "Walker"
    And a registered trainee "bob" named "Bob" "Stone"
    When "alice" deletes the trainee profile of "bob"
    Then the response status is 403
    And "bob" can log in with the registered password

  @trainee-trainers @positive
  Scenario: A trainee assigns trainers
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainer "kate" named "Kate" "Moss" specialized in "BOXING"
    And a registered trainee "alice" named "Alice" "Walker"
    When "alice" assigns the trainers "tom, kate"
    Then the response status is 200
    And the response lists exactly the trainers "tom, kate"
    When "alice" requests the trainee profile of "alice"
    Then the response field "trainers" contains 2 items

  @trainee-trainers @positive @edge-case
  Scenario: Unknown trainers are ignored when assigning trainers
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    When "alice" assigns the trainers "tom, ghost"
    Then the response status is 200
    And the response lists exactly the trainers "tom"

  @trainee-trainers @positive @edge-case
  Scenario: Assigning an empty list removes all trainers
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has the trainers "tom" assigned
    When "alice" assigns the trainers ""
    Then the response status is 200
    And the response contains 0 items

  @trainee-trainers @negative
  Scenario: Assigning trainers with a malformed body is rejected
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" sends a PUT request to "/trainees/{alice}/trainers" with body "not a list"
    Then the response status is 400
    And the response body is "Malformed request"

  @trainee-unassigned-trainers @positive
  Scenario: A trainee sees only the trainers that are not assigned yet
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainer "kate" named "Kate" "Moss" specialized in "BOXING"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has the trainers "tom" assigned
    When "alice" requests the unassigned trainers
    Then the response status is 200
    And the response includes the trainer "kate"
    And the response does not include the trainer "tom"

  @trainee-unassigned-trainers @negative @permissions
  Scenario: A trainer cannot list unassigned trainers of a trainee
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    When "tom" sends a GET request to "/trainees/{tom}/unassigned-trainers"
    Then the response status is 403

  @trainee-trainings @positive
  Scenario Outline: A trainee filters the own trainings
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    And a registered trainer "kate" named "Kate" "Moss" specialized in "BOXING"
    And a registered trainee "alice" named "Alice" "Walker"
    And "alice" has a training with "tom" on "2026-01-15" lasting 45 minutes
    And "alice" has a training with "kate" on "2026-02-20" lasting 60 minutes
    When "alice" requests the trainee trainings with filters:
      | <filter> | <value> |
    Then the response status is 200
    And the response contains <count> items

    Examples:
      | filter       | value      | count |
      | periodFrom   | 2026-01-01 | 2     |
      | periodFrom   | 2026-02-01 | 1     |
      | periodTo     | 2026-01-31 | 1     |
      | periodTo     | 2025-12-31 | 0     |
      | trainerName  | Kate       | 1     |
      | trainingType | Yoga       | 1     |
      | trainingType | Pilates    | 0     |

  @trainee-trainings @negative
  Scenario Outline: Trainings cannot be filtered by invalid values
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" requests the trainee trainings with filters:
      | <filter> | <value> |
    Then the response status is 400

    Examples:
      | filter       | value     |
      | periodFrom   | yesterday |
      | trainingType | Dance     |

  @trainee-activation @positive
  Scenario: A trainee deactivates and reactivates the profile
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" sets the trainee active status to false
    Then the response status is 200
    When "alice" requests the trainee profile of "alice"
    Then the response field "active" is "false"
    When "alice" sets the trainee active status to true
    Then the response status is 200

  @trainee-activation @negative
  Scenario: Setting the status a trainee already has is rejected
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" sets the trainee active status to true
    Then the response status is 409
    And the response body is "Trainee is already active"

  @trainee-activation @negative
  Scenario: An activation request without a status fails validation
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" sends a trainee activation request without a status
    Then the response status is 400
    And the response field "isActive" is "Is Active is required"
