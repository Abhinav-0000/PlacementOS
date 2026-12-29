import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail, User, AlertCircle } from 'lucide-react';
import { Button, Card, Input } from '@/components/ui';
import { useAuth, useToast } from '@/hooks';
import { extractApiError } from '@/api/axiosClient';

export function RegisterPage() {
  const { register } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();

  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const validate = () => {
    const next = {};
    const trimmedName = form.fullName.trim();
    if (!trimmedName) {
      next.fullName = 'Full name is required.';
    } else if (trimmedName.length < 2 || trimmedName.length > 120) {
      next.fullName = 'Full name must be between 2 and 120 characters.';
    }

    const trimmedEmail = form.email.trim();
    if (!trimmedEmail) {
      next.email = 'Email is required.';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(trimmedEmail)) {
      next.email = 'Enter a valid email address.';
    }

    if (!form.password) {
      next.password = 'Password is required.';
    } else if (form.password.length < 8) {
      next.password = 'Password must be at least 8 characters.';
    } else if (form.password.length > 72) {
      next.password = 'Password must not exceed 72 characters.';
    }
    return next;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    const validation = validate();
    setErrors(validation);
    if (Object.keys(validation).length > 0) return;

    setSubmitting(true);
    try {
      const user = await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
      });
      toast({
        tone: 'success',
        title: 'Account created',
        description: `Welcome to PlacementOS, ${user.fullName.split(' ')[0]}.`,
      });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      const apiErr = extractApiError(err, 'Unable to create your account right now.');
      if (Object.keys(apiErr.fieldErrorMap).length > 0) {
        setErrors(apiErr.fieldErrorMap);
      }
      setFormError(apiErr.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Card className="p-6">
      <div className="mb-6">
        <h1 className="font-heading text-xl font-semibold text-ink">Create your account</h1>
        <p className="mt-1 text-xs text-ink-secondary">
          Build an evidence-backed record of your placement preparation.
        </p>
      </div>

      {formError && (
        <div
          role="alert"
          className="mb-4 flex items-start gap-2.5 rounded-control border border-danger/35 bg-danger/10 px-3 py-2.5 text-xs text-danger"
        >
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{formError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <Input
          label="Full name"
          type="text"
          name="fullName"
          autoComplete="name"
          placeholder="Ada Lovelace"
          leftIcon={User}
          value={form.fullName}
          onChange={(e) => {
            setForm((prev) => ({ ...prev, fullName: e.target.value }));
            if (errors.fullName) setErrors((prev) => ({ ...prev, fullName: '' }));
          }}
          error={errors.fullName}
          disabled={submitting}
        />

        <Input
          label="Email address"
          type="email"
          name="email"
          autoComplete="email"
          placeholder="you@college.edu"
          leftIcon={Mail}
          value={form.email}
          onChange={(e) => {
            setForm((prev) => ({ ...prev, email: e.target.value }));
            if (errors.email) setErrors((prev) => ({ ...prev, email: '' }));
          }}
          error={errors.email}
          disabled={submitting}
        />

        <div className="relative">
          <Input
            label="Password"
            type={showPassword ? 'text' : 'password'}
            name="password"
            autoComplete="new-password"
            placeholder="Minimum 8 characters"
            leftIcon={Lock}
            inputClassName="pr-10"
            value={form.password}
            onChange={(e) => {
              setForm((prev) => ({ ...prev, password: e.target.value }));
              if (errors.password) setErrors((prev) => ({ ...prev, password: '' }));
            }}
            error={errors.password}
            helperText="Use 8–72 characters. Passwords are stored securely with BCrypt."
            disabled={submitting}
          />
          <button
            type="button"
            onClick={() => setShowPassword((prev) => !prev)}
            aria-label={showPassword ? 'Hide password' : 'Show password'}
            className="absolute right-2.5 top-[30px] rounded p-1 text-ink-secondary transition-colors hover:text-ink"
          >
            {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
          </button>
        </div>

        <Button type="submit" className="w-full" loading={submitting}>
          Create account
        </Button>
      </form>

      <p className="mt-5 text-center text-xs text-ink-secondary">
        Already have an account?{' '}
        <Link to="/login" className="font-medium text-accent-text hover:underline">
          Sign in
        </Link>
      </p>
    </Card>
  );
}
