import { useEffect, useState, type FormEvent, type ReactNode } from "react";
import { api, type Market } from "../../api";
import type { ActionProps } from "../../navigation";
import { Button, Input, Select } from "../atoms";
import { Panel } from "../molecules";

const rateKeys = [
  "single",
  "jodi",
  "sp",
  "dp",
  "tp",
  "halfSangam",
  "fullSangam",
] as const;

type RateKey = (typeof rateKeys)[number];

const rateLabels: Record<RateKey, string> = {
  single: "Single Digit",
  jodi: "Jodi",
  sp: "Single Panna",
  dp: "Double Panna",
  tp: "Triple Panna",
  halfSangam: "Half Sangam",
  fullSangam: "Full Sangam",
};

export function RateEditor({
  markets,
  onChanged,
  onError,
}: ActionProps & { markets: Market[] }): ReactNode {
  const [marketId, setMarketId] = useState("");
  const [rates, setRates] = useState<Record<RateKey, string>>({
    single: "",
    jodi: "",
    sp: "",
    dp: "",
    tp: "",
    halfSangam: "",
    fullSangam: "",
  });
  const [minStake, setMinStake] = useState("10");
  const [maxStake, setMaxStake] = useState("10000");

  const market = markets.find((item) => item._id === marketId) ?? markets[0];

  useEffect(() => {
    if (!market) return;
    // Show the payout on Rs 10, for example 95 means Rs 10 -> Rs 95.
    setRates(
      Object.fromEntries(
        rateKeys.map((key) => {
          const rate = market.rateCard?.[key];
          const value =
            rate && rate.denominator > 0
              ? Number(((rate.numerator * 10) / rate.denominator).toFixed(2))
              : "";
          return [key, String(value)];
        })
      ) as Record<RateKey, string>
    );
    setMinStake(String(market.limits.minPaise / 100));
    setMaxStake(String(market.limits.maxPaise / 100));
  }, [market]);

  async function save(event: FormEvent<HTMLFormElement>): Promise<void> {
    event.preventDefault();
    if (!market) return;
    try {
      const card = Object.fromEntries(
        rateKeys.map((key) => {
          const text = rates[key].trim();
          if (!/^\d+(\.\d{1,2})?$/.test(text) || Number(text) <= 0) {
            throw new Error(`Invalid ${rateLabels[key]} rate.`);
          }
          // Input is the payout on Rs 10. Store rate = input / 10.
          const numerator = Math.round(Number(text) * 10);
          return [key, { numerator, denominator: 100 }];
        })
      );
      const minPaise = Number(minStake) * 100;
      const maxPaise = Number(maxStake) * 100;
      if (
        !Number.isSafeInteger(minPaise) ||
        !Number.isSafeInteger(maxPaise) ||
        minPaise <= 0 ||
        minPaise > maxPaise
      ) {
        throw new Error("Invalid stake limits.");
      }
      await api(`/admin/markets/${market._id}`, {
        method: "PATCH",
        body: JSON.stringify({
          rateCard: card,
          limits: { minPaise, maxPaise },
        }),
      });
      onChanged(
        "Market rates and limits saved. Existing bets retain their locked rates."
      );
    } catch (cause) {
      onError(cause);
    }
  }

  if (!market) return null;

  return (
    <Panel title="Rates and limits">
      <form className="formGrid" onSubmit={(event) => void save(event)}>
        <Select
          label="Market"
          value={market._id}
          onChange={(event) => setMarketId(event.target.value)}
        >
          {markets.map((item) => (
            <option key={item._id} value={item._id}>
              {item.name}
            </option>
          ))}
        </Select>
        <span />
        {rateKeys.map((key) => (
          <Input
            key={key}
            label={`${rateLabels[key]} - payout on Rs 10`}
            type="number"
            min="1"
            step="0.01"
            required
            value={rates[key]}
            onChange={(event) =>
              setRates((current) => ({ ...current, [key]: event.target.value }))
            }
          />
        ))}
        <Input
          label="Minimum stake (₹)"
          type="number"
          min="1"
          step="1"
          required
          value={minStake}
          onChange={(event) => setMinStake(event.target.value)}
        />
        <Input
          label="Maximum stake (₹)"
          type="number"
          min="1"
          step="1"
          required
          value={maxStake}
          onChange={(event) => setMaxStake(event.target.value)}
        />
        <Button type="submit" className="primary">
          Save rates
        </Button>
      </form>
    </Panel>
  );
}
