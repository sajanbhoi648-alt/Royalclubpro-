import type { ReactNode } from "react";
import { rupees, type Dashboard } from "../api";
import { StatCard } from "../components/molecules";
import { SingleAnkGrid } from "../components/organisms";

interface DashboardCardItem {
  title: string;
  value?: string;
  subtitle?: string;
  onClick?: () => void;
}

export function DashboardPage({
  data,
  onError,
  onOpenDeposits,
  onOpenWithdrawals,
}: {
  data: Dashboard | null;
  onError: (cause: unknown) => void;
  onOpenDeposits?: () => void;
  onOpenWithdrawals?: () => void;
}): ReactNode {
  const cards: readonly DashboardCardItem[] = [
    {
      title: "Pending Deposits",
      value: data ? (data.pendingDeposits ?? 0).toLocaleString("en-IN") : undefined,
      subtitle: data
        ? `Pending amount: ${rupees(data.pendingDepositPaise ?? 0)}`
        : undefined,
      onClick: onOpenDeposits,
    },
    {
      title: "Pending Withdrawals",
      value: data
        ? (data.pendingWithdrawals ?? 0).toLocaleString("en-IN")
        : undefined,
      subtitle: data
        ? `Pending amount: ${rupees(data.pendingWithdrawalPaise ?? 0)}`
        : undefined,
      onClick: onOpenWithdrawals,
    },
    {
      title: "Total Users",
      value: data ? data.users.toLocaleString("en-IN") : undefined,
      subtitle: data
        ? `Today User: ${data.todayUsers.toLocaleString("en-IN")}`
        : undefined,
    },
    {
      title: "Markets",
      value: data ? data.markets.toLocaleString("en-IN") : undefined,
    },
    {
      title: "Today's bids",
      value: data ? rupees(data.todayBidPaise) : undefined,
    },
    {
      title: "Today's deposits",
      value: data ? rupees(data.todayDepositPaise) : undefined,
      subtitle: data
        ? `Total Deposit: ${rupees(data.totalDepositPaise)}`
        : undefined,
    },
    {
      title: "Today's withdrawals",
      value: data ? rupees(data.todayWithdrawalPaise) : undefined,
      subtitle: data
        ? `Total Withdraw: ${rupees(data.totalWithdrawalPaise)}`
        : undefined,
    },
    {
      title: "User wallet balance",
      value: data ? rupees(data.walletBalancePaise) : undefined,
    },
    {
      title: "Total win amount",
      value: data ? rupees(data.totalWinPaise) : undefined,
    },
    {
      title: "Total manually added wallet balance",
      value: data ? rupees(data.totalManualAddedPaise) : undefined,
    },
    {
      title: "Total online deposits",
      value: data ? rupees(data.totalOnlineDepositPaise) : undefined,
    },
    {
      title: "Total withdrawals",
      value: data ? rupees(data.totalWithdrawalPaise) : undefined,
    },
    {
      title: "Total bets",
      value: data ? data.bets.toLocaleString("en-IN") : undefined,
    },
    {
      title: "Result days",
      value: data ? data.results.toLocaleString("en-IN") : undefined,
    },
  ];

  return (
    <>
      <div className="stats">
        {cards.map((card) => (
          <StatCard
            key={card.title}
            title={card.title}
            value={card.value}
            subtitle={card.subtitle}
            onClick={card.onClick}
          />
        ))}
      </div>
      <SingleAnkGrid onError={onError} />
    </>
  );
}
