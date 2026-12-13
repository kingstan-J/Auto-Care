import { useEffect, useState } from 'react';
import { Award, Copy, Gift, Share2 } from 'lucide-react';
import { LoadingState } from '../components/StateFeedback';
import { fetchMyLoyalty, redeemLoyaltyReward } from '../services/advancedService';

export default function CustomerLoyaltyTab({ onMessage }) {
  const [loyalty, setLoyalty] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busyCode, setBusyCode] = useState('');

  const reload = async () => {
    const res = await fetchMyLoyalty();
    setLoyalty(res.data || null);
  };

  useEffect(() => {
    let active = true;
    fetchMyLoyalty()
      .then((res) => {
        if (active) setLoyalty(res.data || null);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleCopyReferral = () => {
    if (!loyalty?.referralCode) return;
    navigator.clipboard?.writeText(loyalty.referralCode).catch(() => {});
    onMessage?.({
      type: 'success',
      text: `Referral code ${loyalty.referralCode} copied! Share with friends for +100 pts on sign-up.`,
    });
  };

  const handleRedeem = async (rewardCode) => {
    setBusyCode(rewardCode);
    try {
      const res = await redeemLoyaltyReward(rewardCode);
      onMessage?.({
        type: 'success',
        text: `Reward voucher ${res.data?.voucherCode} unlocked!`,
      });
      await reload();
    } catch (err) {
      onMessage?.({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to redeem reward.',
      });
    } finally {
      setBusyCode('');
    }
  };

  if (loading) return <LoadingState message="Loading loyalty points & rewards..." />;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl bg-[#0A1128] p-6 text-white shadow-sm">
          <p className="text-xs font-bold tracking-wider text-orange-400 uppercase">
            Available Balance
          </p>
          <p className="mt-2 text-3xl font-extrabold">{loyalty?.availablePoints ?? 0} pts</p>
          <p className="mt-1 text-xs text-slate-300">Tier: {loyalty?.tier || 'SILVER'}</p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2">
            <Award className="h-5 w-5 text-orange-500" />
            <p className="text-xs font-bold text-slate-500 uppercase">Lifetime Earned</p>
          </div>
          <p className="mt-2 text-2xl font-extrabold text-slate-900">
            {loyalty?.totalEarnedPoints ?? 0} pts
          </p>
          <p className="mt-1 text-xs text-slate-500">
            Redeemed: {loyalty?.totalRedeemedPoints ?? 0} pts
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center gap-2">
            <Share2 className="h-5 w-5 text-orange-500" />
            <p className="text-xs font-bold text-slate-500 uppercase">Your Referral Code</p>
          </div>
          <div className="mt-2 flex items-center justify-between gap-2">
            <span className="font-mono text-lg font-extrabold text-slate-900">
              {loyalty?.referralCode || '—'}
            </span>
            <button
              type="button"
              onClick={handleCopyReferral}
              className="inline-flex items-center gap-1 rounded-lg bg-slate-100 px-3 py-1.5 text-xs font-bold text-slate-800 hover:bg-orange-50 hover:text-orange-700"
            >
              <Copy className="h-3.5 w-3.5" /> Copy
            </button>
          </div>
          <p className="mt-1 text-[11px] text-slate-500">
            Invite friends at sign-up: +50 pts for them, +100 pts for you.
          </p>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="space-y-3">
          <div className="flex items-center gap-2">
            <Gift className="h-5 w-5 text-orange-500" />
            <h2 className="text-lg font-bold text-slate-900">Eligible Rewards Catalog</h2>
          </div>
          {(loyalty?.rewardsCatalog || []).map((item) => (
            <div
              key={item.rewardCode}
              className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
            >
              <div>
                <h3 className="text-sm font-bold text-slate-900">{item.title}</h3>
                <p className="mt-0.5 text-xs text-slate-600">{item.description}</p>
                <p className="mt-1 text-xs font-extrabold text-orange-600">
                  Cost: {item.pointsRequired} pts
                </p>
              </div>
              <button
                type="button"
                disabled={!item.eligible || busyCode === item.rewardCode}
                onClick={() => handleRedeem(item.rewardCode)}
                className="rounded-xl bg-orange-500 px-4 py-2 text-xs font-bold text-white hover:bg-orange-600 disabled:cursor-not-allowed disabled:bg-slate-200 disabled:text-slate-500"
              >
                {busyCode === item.rewardCode ? 'Redeeming...' : 'Redeem'}
              </button>
            </div>
          ))}
        </div>

        <div className="space-y-4">
          <div className="space-y-2">
            <h2 className="text-lg font-bold text-slate-900">
              My Vouchers ({loyalty?.redemptions?.length || 0})
            </h2>
            {(loyalty?.redemptions || []).map((v) => (
              <div
                key={v.id}
                className="flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-xs"
              >
                <div>
                  <p className="font-bold text-emerald-950">{v.rewardTitle}</p>
                  <p className="font-mono font-bold text-emerald-700">Code: {v.voucherCode}</p>
                </div>
                <span className="rounded-full bg-white px-2.5 py-0.5 font-bold text-emerald-800">
                  {v.status}
                </span>
              </div>
            ))}
          </div>

          <div className="space-y-2">
            <h2 className="text-lg font-bold text-slate-900">Points History</h2>
            {(loyalty?.transactions || []).length === 0 ? (
              <p className="rounded-xl border border-slate-200 bg-white p-4 text-xs text-slate-500">
                Complete paid services, spare-parts orders, or referrals to earn loyalty points.
              </p>
            ) : (
              <div className="divide-y divide-slate-100 rounded-2xl border border-slate-200 bg-white">
                {loyalty.transactions.map((tx) => (
                  <div key={tx.id} className="flex items-center justify-between px-4 py-3 text-xs">
                    <div>
                      <p className="font-semibold text-slate-800">{tx.description}</p>
                      <p className="text-[11px] text-slate-500">{tx.sourceType}</p>
                    </div>
                    <span
                      className={`font-extrabold ${
                        tx.pointsDelta >= 0 ? 'text-emerald-700' : 'text-orange-600'
                      }`}
                    >
                      {tx.pointsDelta >= 0 ? `+${tx.pointsDelta}` : tx.pointsDelta} pts
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
