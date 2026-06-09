# InternFlow — Internship Management System (Frontend)

A comprehensive, role-based web application for managing university internship workflows. The system serves four distinct user roles — **Admin**, **Student**, **Coordinator**, and **Company Supervisor** — each with dedicated portals for managing semesters, internship applications, reports, evaluations, and more.

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Framework** | [React 18](https://react.dev/) with [TypeScript 5](https://www.typescriptlang.org/) |
| **Build Tool** | [Vite 5](https://vitejs.dev/) |
| **Styling** | [Tailwind CSS 3](https://tailwindcss.com/) with semantic design tokens |
| **UI Components** | [shadcn/ui](https://ui.shadcn.com/) (Radix primitives + Tailwind) |
| **Routing** | [React Router 6](https://reactrouter.com/) |
| **Forms** | [React Hook Form](https://react-hook-form.com/) + [Zod](https://zod.dev/) validation |
| **Charts** | [Recharts](https://recharts.org/) |
| **State / Data** | [TanStack React Query](https://tanstack.com/query) |
| **HTTP Client** | Axios *(to be integrated — see Mock-to-API section)* |

---

## Prerequisites & Setup

### Prerequisites

- **Node.js** ≥ 18 (LTS recommended)
- **npm** ≥ 9 (ships with Node.js) or **bun**

### Getting Started

```bash
# 1. Clone the repository
git clone <repository-url>
cd internflow-frontend

# 2. Install dependencies
npm install

# 3. Start the development server
npm run dev
```

The app will be available at **http://localhost:8080**.

> **Tip:** Use the "Quick Demo Access" buttons on the login page to switch between roles instantly.

---

## Folder Architecture

```
src/
├── components/          # Shared, reusable components
│   ├── AppSidebar.tsx       # Role-aware sidebar navigation
│   ├── DashboardLayout.tsx  # Global layout shell (sidebar + header + content)
│   ├── NavLink.tsx          # Active-aware navigation link
│   └── ui/                  # shadcn/ui primitives (Button, Card, Dialog, Table…)
│
├── contexts/            # React Context providers
│   └── AuthContext.tsx      # Authentication state & role management
│
├── hooks/               # Custom React hooks
│   ├── use-mobile.tsx       # Responsive breakpoint detection
│   └── use-toast.ts         # Toast notification hook
│
├── lib/                 # Utility functions
│   └── utils.ts             # cn() helper for Tailwind class merging
│
├── pages/               # Route-level page components (feature-based)
│   ├── LoginPage.tsx        # Login & password recovery
│   ├── Index.tsx            # Landing redirect
│   ├── NotFound.tsx         # 404 page
│   ├── admin/               # Admin portal pages
│   │   ├── AdminDashboard.tsx
│   │   ├── AdminUsersPage.tsx
│   │   ├── AdminSemestersPage.tsx
│   │   ├── AdminRulesPage.tsx
│   │   └── AdminFAQPage.tsx
│   ├── student/             # Student portal pages
│   │   ├── StudentInternshipsPage.tsx
│   │   ├── StudentReportPage.tsx
│   │   ├── StudentSurveysPage.tsx
│   │   └── StudentFAQPage.tsx
│   ├── coordinator/         # Coordinator portal pages
│   │   ├── CoordinatorSemestersPage.tsx
│   │   ├── CoordinatorStudentsPage.tsx
│   │   └── CoordinatorStatisticsPage.tsx
│   └── supervisor/          # Company Supervisor portal pages
│       ├── SupervisorReportPage.tsx
│       ├── SupervisorResultPage.tsx
│       └── SupervisorEvaluationPage.tsx
│
├── App.tsx              # Root component with route definitions
├── main.tsx             # Application entry point
└── index.css            # Global styles & design tokens
```

### Feature-Based Architecture

Pages are organized by **user role** (`admin/`, `student/`, `coordinator/`, `supervisor/`). Each folder is a self-contained feature module — all mock data, interfaces, and UI logic for that role live inside its page files. This makes it straightforward for different team members to work on separate portals without merge conflicts.

---

## Our "Mock to API" Workflow

The frontend is **fully functional with mock data** so you can develop and review UI without a running backend. Here's how to transition to real API calls:

### Current Pattern (Mock)

Every page follows this convention:

```tsx
// 1. TypeScript interface for the data
interface Internship {
  id: string;
  company: string;
  status: "pending" | "approved" | "rejected";
}

// 2. Mock data array
const mockInternships: Internship[] = [
  { id: "1", company: "Acme Corp", status: "approved" },
  // ...
];

// 3. API stub function (logs to console)
const onApprove = (id: string) => {
  console.log("API: approveInternship()", { id });
};
```

### Target Pattern (Real API)

Replace mock data with Axios calls and TanStack Query:

```tsx
// src/api/internships.ts
import axios from "axios";

const api = axios.create({ baseURL: import.meta.env.VITE_API_URL });

export const getInternships = () =>
  api.get<Internship[]>("/api/internships").then((r) => r.data);

export const approveInternship = (id: string) =>
  api.post(`/api/internships/${id}/approve`);
```

```tsx
// In your page component
import { useQuery, useMutation } from "@tanstack/react-query";
import { getInternships, approveInternship } from "@/api/internships";

const { data: internships } = useQuery({
  queryKey: ["internships"],
  queryFn: getInternships,
});

const approveMutation = useMutation({
  mutationFn: approveInternship,
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ["internships"] }),
});
```

> **Convention:** Search for `console.log("API:` across the codebase to find every stub that needs wiring up.

---

## Available Scripts

| Command | Description |
|---|---|
| `npm run dev` | Start the Vite development server with HMR on port **8080** |
| `npm run build` | Type-check with `tsc` and create a production build in `dist/` |
| `npm run lint` | Run ESLint across all TypeScript/TSX files |
| `npm run preview` | Serve the production build locally for testing |

---

## Coding Standards

- **ESLint** is pre-configured — run `npm run lint` before committing and fix all warnings.
- **Use shadcn/ui components** (`Button`, `Card`, `Dialog`, `Table`, etc.) before writing custom markup or CSS.
- **Design tokens only** — never use raw color values (e.g., `text-white`, `bg-blue-500`). Use semantic tokens from `index.css` such as `bg-primary`, `text-muted-foreground`, `border-border`.
- **TypeScript interfaces** — define explicit types for all data models and props; avoid `any`.
- **File naming** — PascalCase for components (`AdminDashboard.tsx`), kebab-case for hooks (`use-mobile.tsx`).

---

## Environment Variables

Create a `.env.local` file in the project root when connecting to the backend:

```env
VITE_API_URL=http://localhost:8080/api
```

All environment variables must be prefixed with `VITE_` to be exposed to the client bundle.

---

## License

Internal university project — not licensed for public distribution.
