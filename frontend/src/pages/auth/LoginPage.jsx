import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, Lock, Mail, AlertCircle } from 'lucide-react';
import { Button, Card, Input } from '@/components/ui';
import { useAuth, useToast } from '@/hooks';
import { extractApiError } from '@/api/axiosClient';

export function LoginPage() {
  const { login } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from?.pathname || '/dashboard';

  const [form, setForm] = useState({ email: '', password: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const validate = () => {
    const next = {};
    if (!form.email.trim()) {
      next.email = 'Email is required.';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
      next.email = 'Enter a valid email address.';
    }
    if (!form.password) {
      next.password = 'Password is required.';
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
      const user = await login({
        email: form.email.trim(),
        password: form.password,
      });
      toast({
        tone: 'success',
        title: `Welcome back, ${user.fullName.split(' ')[0]}`,
      });
      navigate(redirectTo, { replace: true });
    } catch (err) {
      const apiErr = extractApiError(err, 'Unable to sign in. Please check your credentials.');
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
        <h1 className="font-heading text-xl font-semibold text-ink">Sign in to PlacementOS</h1>
        <p className="mt-1 text-xs text-ink-secondary">
          Continue tracking your DSA progress and placement readiness.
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
            autoComplete="current-password"
            placeholder="Enter your password"
            leftIcon={Lock}
            inputClassName="pr-10"
            value={form.password}
            onChange={(e) => {
              setForm((prev) => ({ ...prev, password: e.target.value }));
              if (errors.password) setErrors((prev) => ({ ...prev, password: '' }));
            }}
            error={errors.password}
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
          Sign in
        </Button>
      </form>

      <p className="mt-5 text-center text-xs text-ink-secondary">
        New to PlacementOS?{' '}
        <Link to="/register" className="font-medium text-accent-text hover:underline">
          Create an account
        </Link>
      </p>
    </Card>
  );
}
