import { useEffect, useState } from 'react';
import { AlertCircle, CheckCircle2, KeyRound, Loader2, Save, User } from 'lucide-react';
import { LoadingState } from '../components/StateFeedback';
import { useAuth } from '../hooks/useAuth';
import {
  changeOwnPassword,
  fetchCustomerProfile,
  fetchMechanicProfile,
  updateCustomerProfile,
  updateMechanicSelfProfile,
  updateOwnUserProfile,
} from '../services/dashboardService';

export default function ProfilePage() {
  const { user, refreshUser, logout } = useAuth();
  const [loading, setLoading] = useState(true);
  const [profileForm, setProfileForm] = useState({
    fullName: '',
    phone: '',
    address: '',
    city: '',
    preferredContactMethod: 'EMAIL',
    emergencyContact: '',
    bio: '',
    available: true,
  });
  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });
  const [profileMsg, setProfileMsg] = useState(null);
  const [passwordMsg, setPasswordMsg] = useState(null);
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPassword, setSavingPassword] = useState(false);

  useEffect(() => {
    let active = true;

    async function load() {
      if (!user) return;
      try {
        if (user.role === 'CUSTOMER') {
          const res = await fetchCustomerProfile();
          const d = res.data;
          if (active && d) {
            setProfileForm((p) => ({
              ...p,
              fullName: d.fullName || '',
              phone: d.phone || '',
              address: d.address || '',
              city: d.city || '',
              preferredContactMethod: d.preferredContactMethod || 'EMAIL',
              emergencyContact: d.emergencyContact || '',
            }));
          }
        } else if (user.role === 'MECHANIC') {
          const res = await fetchMechanicProfile();
          const d = res.data;
          if (active && d) {
            setProfileForm((p) => ({
              ...p,
              fullName: d.fullName || '',
              phone: d.phone || '',
              bio: d.bio || '',
              available: Boolean(d.available),
            }));
          }
        } else if (active) {
          setProfileForm((p) => ({
            ...p,
            fullName: user.fullName || '',
            phone: user.phone || '',
          }));
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    load();
    return () => {
      active = false;
    };
  }, [user]);

  const handleProfileSubmit = async (e) => {
    e.preventDefault();
    setProfileMsg(null);
    setSavingProfile(true);

    try {
      if (user.role === 'CUSTOMER') {
        await updateCustomerProfile({
          fullName: profileForm.fullName,
          phone: profileForm.phone,
          address: profileForm.address,
          city: profileForm.city,
          preferredContactMethod: profileForm.preferredContactMethod,
          emergencyContact: profileForm.emergencyContact,
        });
      } else if (user.role === 'MECHANIC') {
        await updateMechanicSelfProfile({
          phone: profileForm.phone,
          bio: profileForm.bio,
          available: profileForm.available,
        });
      } else {
        await updateOwnUserProfile({
          fullName: profileForm.fullName,
          phone: profileForm.phone,
        });
      }
      await refreshUser();
      setProfileMsg({ type: 'success', text: 'Profile updated successfully.' });
    } catch (err) {
      setProfileMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update profile.',
      });
    } finally {
      setSavingProfile(false);
    }
  };

  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setPasswordMsg(null);

    if (passwordForm.newPassword.length < 8) {
      setPasswordMsg({ type: 'error', text: 'New password must be at least 8 characters.' });
      return;
    }
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setPasswordMsg({ type: 'error', text: 'New passwords do not match.' });
      return;
    }

    setSavingPassword(true);
    try {
      await changeOwnPassword({
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword,
      });
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setPasswordMsg({
        type: 'success',
        text: 'Password updated and existing tokens invalidated. Signing you out...',
      });
      setTimeout(() => {
        logout();
      }, 1500);
    } catch (err) {
      setPasswordMsg({
        type: 'error',
        text: err?.response?.data?.message || 'Unable to update password.',
      });
    } finally {
      setSavingPassword(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12">
        <LoadingState message="Loading account profile..." />
      </div>
    );
  }

  return (
    <div className="bg-slate-50 py-10">
      <div className="mx-auto max-w-4xl space-y-8 px-4 sm:px-6 lg:px-8">
        <div className="rounded-2xl bg-[#0A1128] p-6 text-white sm:p-8">
          <div className="flex items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-orange-500 text-white">
              <User className="h-5 w-5" />
            </span>
            <div>
              <p className="text-xs font-bold tracking-wider text-orange-400 uppercase">
                {user?.role} Account
              </p>
              <h1 className="text-2xl font-extrabold">{user?.fullName}</h1>
              <p className="text-xs text-slate-300">{user?.email}</p>
            </div>
          </div>
        </div>

        {/* Profile Form */}
        <form
          onSubmit={handleProfileSubmit}
          className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8"
        >
          <h2 className="text-lg font-bold text-slate-900">Account &amp; Profile Details</h2>

          {profileMsg && (
            <div
              className={`flex items-center gap-2 rounded-xl border p-3.5 text-xs font-medium ${
                profileMsg.type === 'success'
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                  : 'border-red-200 bg-red-50 text-red-900'
              }`}
            >
              {profileMsg.type === 'success' ? (
                <CheckCircle2 className="h-4 w-4 shrink-0" />
              ) : (
                <AlertCircle className="h-4 w-4 shrink-0" />
              )}
              <span>{profileMsg.text}</span>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="text-xs font-semibold text-slate-700">Full Name</label>
              <input
                type="text"
                disabled={user?.role === 'MECHANIC'}
                value={profileForm.fullName}
                onChange={(e) => setProfileForm((p) => ({ ...p, fullName: e.target.value }))}
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm disabled:bg-slate-100"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Phone</label>
              <input
                type="tel"
                value={profileForm.phone}
                onChange={(e) => setProfileForm((p) => ({ ...p, phone: e.target.value }))}
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
          </div>

          {user?.role === 'CUSTOMER' && (
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label className="text-xs font-semibold text-slate-700">Address</label>
                <input
                  type="text"
                  value={profileForm.address}
                  onChange={(e) => setProfileForm((p) => ({ ...p, address: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">City</label>
                <input
                  type="text"
                  value={profileForm.city}
                  onChange={(e) => setProfileForm((p) => ({ ...p, city: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">Preferred Contact</label>
                <select
                  value={profileForm.preferredContactMethod}
                  onChange={(e) =>
                    setProfileForm((p) => ({ ...p, preferredContactMethod: e.target.value }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                >
                  <option value="EMAIL">Email</option>
                  <option value="PHONE">Phone</option>
                  <option value="SMS">SMS</option>
                </select>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700">Emergency Contact</label>
                <input
                  type="text"
                  value={profileForm.emergencyContact}
                  onChange={(e) =>
                    setProfileForm((p) => ({ ...p, emergencyContact: e.target.value }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
            </div>
          )}

          {user?.role === 'MECHANIC' && (
            <div className="space-y-4">
              <div>
                <label className="text-xs font-semibold text-slate-700">Specialist Bio</label>
                <textarea
                  rows={3}
                  value={profileForm.bio}
                  onChange={(e) => setProfileForm((p) => ({ ...p, bio: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <label className="flex items-center gap-2 text-sm text-slate-700">
                <input
                  type="checkbox"
                  checked={profileForm.available}
                  onChange={(e) =>
                    setProfileForm((p) => ({ ...p, available: e.target.checked }))
                  }
                  className="h-4 w-4 rounded border-slate-300 text-orange-500"
                />
                Available for new workshop task assignments
              </label>
            </div>
          )}

          <button
            type="submit"
            disabled={savingProfile}
            className="inline-flex items-center gap-2 rounded-xl bg-[#0A1128] px-5 py-2.5 text-sm font-bold text-white transition hover:bg-orange-500 disabled:opacity-60"
          >
            {savingProfile ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            Save Profile
          </button>
        </form>

        {/* Change Password */}
        <form
          onSubmit={handlePasswordSubmit}
          className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8"
        >
          <h2 className="flex items-center gap-2 text-lg font-bold text-slate-900">
            <KeyRound className="h-5 w-5 text-orange-500" />
            Change Password
          </h2>

          {passwordMsg && (
            <div
              className={`flex items-center gap-2 rounded-xl border p-3.5 text-xs font-medium ${
                passwordMsg.type === 'success'
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                  : 'border-red-200 bg-red-50 text-red-900'
              }`}
            >
              <span>{passwordMsg.text}</span>
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <label className="text-xs font-semibold text-slate-700">Current Password</label>
              <input
                type="password"
                value={passwordForm.currentPassword}
                onChange={(e) =>
                  setPasswordForm((p) => ({ ...p, currentPassword: e.target.value }))
                }
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">New Password</label>
              <input
                type="password"
                value={passwordForm.newPassword}
                onChange={(e) =>
                  setPasswordForm((p) => ({ ...p, newPassword: e.target.value }))
                }
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
            <div>
              <label className="text-xs font-semibold text-slate-700">Confirm Password</label>
              <input
                type="password"
                value={passwordForm.confirmPassword}
                onChange={(e) =>
                  setPasswordForm((p) => ({ ...p, confirmPassword: e.target.value }))
                }
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={savingPassword}
            className="inline-flex items-center gap-2 rounded-xl bg-orange-500 px-5 py-2.5 text-sm font-bold text-white transition hover:bg-orange-600 disabled:opacity-60"
          >
            {savingPassword && <Loader2 className="h-4 w-4 animate-spin" />}
            Update Password
          </button>
        </form>
      </div>
    </div>
  );
}
