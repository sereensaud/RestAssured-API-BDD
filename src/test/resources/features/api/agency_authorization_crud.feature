@api
Feature: Agency - Authorization and CRUD

  Background:
    Given I set base API url

  # -------------------------------------------------------
  # Case 2 - Unauthorized Agency Creation
  # -------------------------------------------------------
  Scenario Outline: Create agency without token should be rejected
    When I send POST request to "AGENCY_CREATE" endpoint without auth using:
      | name    | <name>    |
      | address | <address> |
      | phone   | <phone>   |
      | email   | <email>   |
    Then response status code should be 500
    And response should contain message "<message>"

    Examples:
      | name      | address    | phone      | email        | message               |
      | YOUR_NAME | some value | 1234567890 | YOUR_EMAIL   | Please authenticate   |

  # -------------------------------------------------------
  # Case 3 - Authorized Agency Creation + Fetch
  # -------------------------------------------------------
  Scenario Outline: Create agency with token and fetch by id
    When I send POST request to "LOGIN" endpoint with email "<loginEmail>" and password "<loginPassword>"
    Then response status code should be 200
    And I store access token from response

    When I send POST request to "AGENCY_CREATE" endpoint with auth using:
      | name    | <name>    |
      | address | <address> |
      | phone   | <phone>   |
      | email   | <email>   |
    Then response status code should be 200
    And I store agency id from response

    When I send GET request to "AGENCY_GET_BY_ID" endpoint with stored id and auth
    Then response status code should be 200
    And agency response should match created values

    Examples:
      | loginEmail       | loginPassword | name      | address    | phone      | email        |
      | admin@gmail.com  | admin@123     | YOUR_NAME | some value | 1234567890 | YOUR_EMAIL   |
