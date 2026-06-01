Feature: Stock Portfolio Rebalancer

  Assumptions:
  1. The system only trades whole shares (no fractional shares allowed).
  2. Buy and sell decisions are based on the gap between current and target percentages.
  3. The total account value must be at least $1000.00 to run a rebalance.
  4. The desired target percentages for all securities must add up to exactly 100%.
  5. If a security is already at its target percentage, no trades are made for it.
  6. Each security is calculated independently based on the total value of the account.
  7. Individual security target percentage must be between 0% and 100%.
  8. Fractional shares are always rounded down to the nearest whole number so the user never runs out of money.
  9. When liquidating a security (target percentage = 0%), the system estimates number of whole shares.

  Scenario: Scenario 1: Process a standard mix of buys, sells, and unchanged stocks
    Given a total asset value of 100000
    And a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | IBM    | 10             | 20            | 150        |
      | MSFT   | 20             | 20            | 90         |
      | ORCL   | 30             | 20            | 220        |
      | AAPL   | 20             | 20            | 450        |
      | HD     | 20             | 20            | 70         |
    When the balancing calculations are run
    Then the rebalancing instructions should be:
      | Symbol | Shares to Transact |
      | IBM    | 66                 |
      | MSFT   | 0                  |
      | ORCL   | -45                |
      | AAPL   | 0                  |
      | HD     | 0                  |

  Scenario: Scenario 2: Return zero shares to transact when portfolio is already balanced
    Given a total asset value of 5000
    And portfolio securities' current percentages exactly match target percentages:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | SEC1   | 40             | 40            | 100        |
      | SEC2   | 60             | 60            | 200        |
    When the balancing calculations are run
    Then the rebalancing instructions should be:
      | Symbol | Shares to Transact |
      | SEC1   | 0                  |
      | SEC2   | 0                  |

  Scenario: Scenario 3: Completely sell off a security when its target percentage is set to zero
    Given a total asset value of 9999.99
    And a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | SEC1   | 100            | 0             | 200        |
      | SEC2   | 0              | 100           | 100        |
    When the balancing calculations are run
    Then the rebalancing instructions should be:
      | Symbol | Shares to Transact |
      | TSLA   | -50                |
      | AAPL   | 99                 |

  Scenario: Scenario 4: Round down share counts to prevent spending more cash than available
    Given a total asset value of 1999.99
    And a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | SEC1   | 0              | 100           | 1000.00    |
    When the balancing calculations are run
    Then the rebalancing instructions should be:
      | Symbol | Shares to Transact |
      | SEC1   | 1                  |

  Scenario: Scenario 5: Return zero shares if the security unit price is more expensive than the whole total asset value
    Given a total asset value of 2500
    And a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | SEC1   | 0              | 100           | 2500.01    |
    When the balancing calculations are run
    Then the rebalancing instructions should be:
      | Symbol | Shares to Transact |
      | SEC1   | 0                  |

  Scenario: Scenario 6: Handle penny stocks (low unit price)
    Given a total asset value of 10000000
    And a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | SEC1   | 0              | 5             | 0.01       |
      | SEC2   | 100            | 95            | 500        |
    When the balancing calculations are run
    Then the rebalancing instructions should be:
      | Symbol | Shares to Transact |
      | SEC1   | 50000000           |
      | SEC2   | -1000              |

  Scenario Outline: Scenario 7: Reject calculations when total asset value is smaller than minimum
    Given a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight | Unit Price |
      | SEC1   | 100            | 100           | 1          |
    When the balancing calculations are run with a total asset value of "<Invalid Total Asset>"
    Then the system should reject the calculation
    And throw an error with the message "Total asset value must be greater than or equal to"

    Examples:
      | Invalid Total Asset |
      | 0.00                |
      | -0.01               |
      | 999.99              |

  Scenario Outline: Scenario 8: Reject calculations if desired target percentages do not total 100%
    Given a total asset value of 100000
    And a portfolio with the following securities:
      | Symbol | Current Weight | Target Weight     | Unit Price |
      | SEC1   | 0              | <Target Weight 1> | 1          |
      | SEC2   | 0              | <Target Weight 2> | 2          |
    When the balancing calculations are run
    Then the system should reject the calculation
    And throw an error with the message "Total target percentages must be exactly 100"

    Examples:
      | Target Weight 1 | Target Weight 2 |
      | 50              | 49.99           |
      | 50              | 50.01           |

  Scenario: Scenario 9: Empty portfolio (list of securities) should be rejected
    Given a total asset value of 10000
    And an empty portfolio list
    When the balancing calculations are run
    Then the system should reject the calculation
    And throw an error with the message "cannot be empty"

  Scenario Outline: Scenario 10: Reject creation of invalid security - <Reason>
    When An attempt to build a security with current weight "<Current Weight>", target weight "<Target Weight>", and unit price "<Unit Price>"
    Then the system should reject the creation
    And throw an error with the message "<Error Message>"

    Examples:
      | Reason                          | Current Weight | Target Weight | Unit Price | Error Message                                       |
      | Current weight less than 0      | -0.01          | 100           | 150.00     | Current weight percentage must be between 0 and 100 |
      | Current weight greater than 100 | 100.01         | 100           | 150.00     | Current weight percentage must be between 0 and 100 |
      | Target weight less than 0       | 0              | -0.01         | 150.00     | Target weight percentage must be between 0 and 100  |
      | Target weight greater than 100  | 0              | 100.01        | 150.00     | Target weight percentage must be between 0 and 100  |
      | Unit price is zero              | 0              | 100           | 0.00       | Unit price must be greater than 0                   |
      | Unit price is negative          | 0              | 100           | -0.01      | Unit price must be greater than 0                   |
