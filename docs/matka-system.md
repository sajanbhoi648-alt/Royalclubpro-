# Matka system — how the app works

Short notes on the standard matka rules and how this app maps to them.

## Numbers

- Panna (patti) = 3 digits. 220 valid pannas: 120 single (all digits different),
  90 double (one pair), 10 triple (all same).
- Ank = last digit of the digit sum. `589` -> `22` -> `2`.
- Jodi = open ank + close ank. `2` + `7` -> `27`. 100 jodis, `00`–`99`.
- Result string = `openPanna - jodi - closePanna`, for example `148 - 31 - 344`.
- Display order puts `0` highest inside a panna (`128`, not `012`).

## Bet types and payout

| Bet | Wins when |
| --- | --- |
| Single digit (open / close) | that side's ank matches |
| Jodi | open ank + close ank matches |
| Single / double / triple panna | that side's panna matches |
| Half sangam | open panna + close ank, or open ank + close panna |
| Full sangam | open panna + close panna |

Rates live in `GameModeDirectory` (single 95, jodi 950, SP 1400, DP 2800,
TP 7000, sangam 10000) and each bid stores its own multiplier.

## Daily flow

1. Admin sets market open/close time and the on/off switch.
2. Member places bids. Open/close side bets are separate; jodi and sangam run
   for the full cycle.
3. Admin declares the open panna. Open-side bets settle.
4. Admin declares the close panna. Close-side bets and the full-cycle bets
   (jodi, sangam) settle in the same transaction.
5. Winners are credited to the wallet and a push notification is sent.

## Rules the code enforces now

- `settleDecision` (`backend/src/store/adminFinanceStore.js`) reads the game tag
  by word, so `SINGLE`, `JODI`, `TWINS`, `RED-JODI`, `CUT-JODI`, `TP`, `PANNA`,
  `SP MOTOR`, `CYCLE PATTI` and `SANGAM` all settle correctly.
- A bid settles only when the result needed for it is declared. Jodi and
  sangam wait until both sides are out.
- `OPEN` settlement touches open-side bids. `CLOSE` settlement touches
  close-side bids plus the full-cycle bids.
- Unknown game tags stay pending, so nothing is paid or written off by mistake.
- Result declaration settles bids by default. Send `settle: false` to skip it.
- The app refuses bids when the market switch is off, or when the clock is
  past the close time even if the switch is still on.
