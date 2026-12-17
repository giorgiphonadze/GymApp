@component @security
Feature: Access control
  As the gym
  I want every non-public endpoint to require a valid token of the right account
  So that members can only see and change their own data

  @negative
  Scenario Outline: Protected endpoints reject anonymous requests
    When an anonymous client sends a <method> request to "<path>"
    Then the response status is 401
    And the response header "WWW-Authenticate" is "Bearer"
    And the response body contains "Authentication required"

    Examples:
      | method | path                                  |
      | GET    | /trainees/someone                     |
      | PUT    | /trainees/someone                     |
      | DELETE | /trainees/someone                     |
      | GET    | /trainees/someone/trainings           |
      | GET    | /trainees/someone/unassigned-trainers |
      | PUT    | /trainees/someone/trainers            |
      | PATCH  | /trainees/someone/active              |
      | GET    | /trainers/someone                     |
      | PUT    | /trainers/someone                     |
      | GET    | /trainers/someone/trainings           |
      | PATCH  | /trainers/someone/active              |
      | POST   | /trainings                            |
      | GET    | /training-types                       |
      | PUT    | /auth/password                        |

  @negative
  Scenario Outline: Requests with an invalid token are rejected
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" requests the trainee profile of "alice" using a <kind> token
    Then the response status is 401
    And the response body is "<message>"

    Examples:
      | kind      | message                    |
      | tampered  | Token signature is invalid |
      | malformed | Token is malformed         |

  @negative
  Scenario: Username and password are not accepted as request authentication
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" requests the trainee profile of "alice" using basic authentication
    Then the response status is 401

  @negative @permissions
  Scenario: A trainee cannot read the profile of another trainee
    Given a registered trainee "alice" named "Alice" "Walker"
    And a registered trainee "bob" named "Bob" "Stone"
    When "alice" requests the trainee profile of "bob"
    Then the response status is 403
    And the response body is "Access denied: the token does not belong to the requested trainee account"

  @negative @permissions
  Scenario: A trainer token cannot be used on trainee endpoints
    Given a registered trainer "tom" named "Tom" "Hardy" specialized in "YOGA"
    When "tom" requests the trainee profile of "tom"
    Then the response status is 403
    And the response body is "Access denied: this resource requires a trainee token, but a trainer token was provided"

  @negative @permissions
  Scenario: A trainee token cannot be used on trainer endpoints
    Given a registered trainee "alice" named "Alice" "Walker"
    When "alice" requests the trainer profile of "alice"
    Then the response status is 403
    And the response body is "Access denied: this resource requires a trainer token, but a trainee token was provided"

  @negative @edge-case
  Scenario: The token of a deleted account can no longer be used
    Given a registered trainee "alice" named "Alice" "Walker"
    And "alice" deletes the trainee profile of "alice"
    When "alice" requests the trainee profile of "alice"
    Then the response status is 401
    And the response body is "Trainee account not found"
