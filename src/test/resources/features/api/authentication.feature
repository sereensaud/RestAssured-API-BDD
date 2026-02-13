@api
Feature: API Authentication

  Background:
    Given I set base API url

  Scenario Outline: Invalid login should return error message
    When I send POST request to "LOGIN" endpoint with email "<email>" and password "<password>"
    Then response status code should be 500
    And response should contain message "<message>"

    Examples:
      | email            | password | message               |
      | admin@gmail.com  | 123456   | Invalid credentials  |
