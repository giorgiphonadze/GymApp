@component @auth
Feature: Authentication
  As a gym member
  I want to log in, log out and manage my password
  So that only I can use my account

  Background:
    Given a registered trainee "alice" named "Alice" "Walker"

  @login @positive
  Scenario: A registered member logs in with valid credentials
    When "alice" logs in with the registered password
    Then the response status is 200
    And the response field "tokenType" is "Bearer"
    And the response field "expiresIn" is "1800"
    And the issued token grants access to the trainee profile of "alice"

  @login @negative
  Scenario Outline: Login is rejected for invalid credentials
    When a user logs in as "<user>" with password "<password>"
    Then the response status is 401
    And the response body is "Login failed: invalid username or password"

    Examples:
      | user    | password |
      | alice   | wrong    |
      | nobody  | secret   |

  @login @negative
  Scenario Outline: A login request with missing credentials fails validation
    When a user logs in as "<user>" with password "<password>"
    Then the response status is 400
    And the response field "<field>" is "<message>"

    Examples:
      | user  | password | field    | message              |
      | alice |          | password | Password is required |
      |       | secret   | username | Username is required |

  @login @negative @brute-force
  Scenario: An account is blocked after three consecutive failed logins
    Given "alice" failed to log in 3 times
    When "alice" logs in with the registered password
    Then the response status is 429
    And the response header "Retry-After" is "300"
    And the response body is "Too many failed login attempts. Try again in 5 minute(s)"

  @login @positive @brute-force
  Scenario: Blocking one account does not affect other accounts
    Given a registered trainee "bob" named "Bob" "Stone"
    And "alice" failed to log in 3 times
    When "bob" logs in with the registered password
    Then the response status is 200

  @login @positive @brute-force @edge-case
  Scenario: A successful login resets the counter of failed attempts
    Given "alice" failed to log in 2 times
    And "alice" is logged in
    And "alice" failed to log in 2 times
    When "alice" logs in with the registered password
    Then the response status is 200

  @logout @positive
  Scenario: Logging out revokes the token
    Given "alice" is logged in
    When "alice" logs out
    Then the response status is 200
    When "alice" requests the trainee profile of "alice"
    Then the response status is 401
    And the response body is "Token has been revoked"

  @logout @negative
  Scenario: Logging out without a token is rejected
    When an anonymous client sends a POST request to "/auth/logout"
    Then the response status is 401
    And the response body contains "Authentication required"

  @change-password @positive
  Scenario: A member changes the password and logs in with the new one
    When "alice" changes the password to "N3wSecret!"
    Then the response status is 200
    And "alice" can log in with password "N3wSecret!"
    And "alice" cannot log in with the registered password

  @change-password @negative
  Scenario: A password change with a wrong old password is rejected
    When "alice" changes the password from "not-my-password" to "N3wSecret!"
    Then the response status is 401
    And the response body is "Password change failed: invalid username or old password"
    And "alice" can log in with the registered password

  @change-password @negative
  Scenario: A password change without a new password fails validation
    When "alice" changes the password to ""
    Then the response status is 400
    And the response field "newPassword" is "New password is required"

  @change-password @negative @permissions
  Scenario: A member cannot change the password of another member
    Given a registered trainee "bob" named "Bob" "Stone"
    When "alice" changes the password of "bob" to "Stolen123"
    Then the response status is 403
    And "bob" can log in with the registered password
