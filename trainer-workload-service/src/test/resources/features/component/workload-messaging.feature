@component @workload-messaging
Feature: Processing workload updates from gym-crm
  As the trainer workload service
  I want to apply the training changes that gym-crm publishes on the message queue
  So that the workload summaries stay correct without gym-crm waiting for me

  @positive
  Scenario: Added and deleted trainings update the trainer workload
    When gym-crm publishes the workload updates:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 90      | ADD    |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 30      | DELETE |
    Then the workload of trainer "Ann.Lee" eventually reports 60 minutes for month 4 of 2026

  @positive
  Scenario: The latest trainer profile from gym-crm is stored with the workload
    Given the following workload updates have been applied:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Ann       | Lee      | true   | 2026-04-10 | 60      | ADD    |
    When gym-crm publishes the workload update:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Ann.Lee | Anna      | Leeson   | false  | 2026-04-20 | 15      | ADD    |
    Then the workload of trainer "Ann.Lee" eventually reports 75 minutes for month 4 of 2026
    And the response field "trainerFirstName" is "Anna"
    And the response field "trainerLastName" is "Leeson"
    And the response field "isActive" is "false"

  @edge-case
  Scenario: Deleting a training of a trainer without workload is ignored
    When gym-crm publishes the workload updates:
      | trainer | firstName | lastName | active | date       | minutes | action |
      | Bob.Ray | Bob       | Ray      | true   | 2026-04-10 | 30      | DELETE |
      | Bob.Ray | Bob       | Ray      | true   | 2026-04-11 | 45      | ADD    |
    Then the workload of trainer "Bob.Ray" eventually reports 45 minutes for month 4 of 2026

  @negative
  Scenario Outline: An incomplete message is moved to the dead letter queue
    When gym-crm publishes the workload update:
      | trainer   | firstName   | lastName | active | date   | minutes   | action   |
      | <trainer> | <firstName> | Ray      | true   | <date> | <minutes> | <action> |
    Then the last message is moved to the dead letter queue with reason "<reason>"
    When a client requests the workload of trainer "<trainer>"
    Then the response status is 404

    Examples:
      | trainer | firstName | date       | minutes | action | reason                                                                    |
      | Bob.Ray |           | 2026-04-10 | 45      | ADD    | trainerFirstName: Trainer first name is required                          |
      | Bob.Ray | Bob       |            | 45      | ADD    | trainingDate: Training date is required                                   |
      | Bob.Ray | Bob       | 2026-04-10 | 0       | ADD    | trainingDurationMinutes: Training duration must be positive               |
      | Bob.Ray | Bob       | 2026-04-10 | 45      |        | actionType: Action type is required                                       |
      | Bob.Ray |           |            | -5      | ADD    | trainerFirstName: Trainer first name is required; trainingDate: Training date is required; trainingDurationMinutes: Training duration must be positive |

  @negative
  Scenario: An unreadable message is moved to the broker dead letter queue after the redeliveries
    When gym-crm publishes the unreadable workload message "{not json"
    Then the unreadable message is moved to the broker dead letter queue as "{not json"
