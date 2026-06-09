import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell, Legend,
} from "recharts";
import { getCoordinatorStatistics } from "@/api/coordinatorApi";
import { Loader2 } from "lucide-react";
import { getFieldLabel } from "@/lib/internshipFieldConstants";

interface KpiDTO {
  totalEnrollments: number;
  totalInternships: number;
  missingInternships: number;
  reportsWaitingReview: number;
}

interface CompanyStatsDTO {
  companyName: string;
  count: number;
}

interface CoordinatorStatisticsDTO {
  semesterId: string | null;
  kpis: KpiDTO;
  internshipStatusDistribution: Record<string, number>;
  reportStatusDistribution: Record<string, number>;
  courseDistribution: Record<string, number>;
  fieldDistribution: Record<string, number>;
  topCompanies: CompanyStatsDTO[];
}

const CHART_COLORS = [
  "hsl(142, 71%, 45%)",
  "hsl(230, 65%, 52%)",
  "hsl(38, 92%, 50%)",
  "hsl(0, 72%, 51%)",
  "hsl(280, 65%, 60%)",
  "hsl(190, 70%, 50%)",
  "hsl(60, 80%, 45%)",
  "hsl(320, 60%, 55%)",
];

function safeEntries(obj: Record<string, number> | null | undefined) {
  if (!obj || typeof obj !== "object") return [];
  return Object.entries(obj);
}

// Custom pie label: renders the count value as a small text inside the slice itself.
// This avoids the Recharts SVG clipping bug where labels at the top/edge get cut off.
const renderPieLabel = ({
  cx, cy, midAngle, innerRadius, outerRadius, value,
}: {
  cx: number; cy: number; midAngle: number;
  innerRadius: number; outerRadius: number; value: number;
}) => {
  const RADIAN = Math.PI / 180;
  const radius = innerRadius + (outerRadius - innerRadius) * 0.55;
  const x = cx + radius * Math.cos(-midAngle * RADIAN);
  const y = cy + radius * Math.sin(-midAngle * RADIAN);
  return (
    <text
      x={x}
      y={y}
      fill="white"
      textAnchor="middle"
      dominantBaseline="central"
      fontSize={13}
      fontWeight={700}
    >
      {value}
    </text>
  );
};

export default function CoordinatorStatisticsPage() {
  const [stats, setStats] = useState<CoordinatorStatisticsDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const [fetchError, setFetchError] = useState(false);

  useEffect(() => {
    const fetchStats = async () => {
      setLoading(true);
      setFetchError(false);
      try {
        const data = await getCoordinatorStatistics();
        setStats(data);
      } catch (error) {
        console.error("Failed to fetch statistics:", error);
        setFetchError(true);
      } finally {
        setLoading(false);
      }
    };
    fetchStats();
  }, []);

  if (loading) {
    return (
      <div className="flex h-[400px] w-full items-center justify-center">
        <Loader2 className="h-8 w-8 animate-spin text-muted-foreground" />
      </div>
    );
  }

  if (fetchError || !stats) {
    return (
      <div className="flex h-[400px] w-full items-center justify-center">
        <p className="text-muted-foreground">Failed to load statistics. Please try refreshing the page.</p>
      </div>
    );
  }

  const { kpis, internshipStatusDistribution, reportStatusDistribution, courseDistribution, fieldDistribution, topCompanies } = stats;

  // Safely map each distribution — uses human-readable labels for field chart
  const internshipStatusData = safeEntries(internshipStatusDistribution).map(([name, value], i) => ({
    name,
    value,
    color: CHART_COLORS[i % CHART_COLORS.length],
  }));

  const reportStatusData = safeEntries(reportStatusDistribution).map(([name, value], i) => ({
    name,
    value,
    color: CHART_COLORS[i % CHART_COLORS.length],
  }));

  const courseData = safeEntries(courseDistribution).map(([course, count]) => ({
    course,
    count,
  }));

  // Field chart uses getFieldLabel so legacy values (AI, NETWORK, RESEARCH) still display nicely
  const fieldData = safeEntries(fieldDistribution).map(([rawName, value], i) => ({
    name: getFieldLabel(rawName),
    value,
    color: CHART_COLORS[i % CHART_COLORS.length],
  }));

  const safeTopCompanies = Array.isArray(topCompanies) ? topCompanies : [];

  const isEmpty = (data: unknown[] | null | undefined) =>
    !Array.isArray(data) || data.length === 0;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Statistics</h1>
        <p className="text-muted-foreground">Aggregated metrics for the active semester.</p>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-4 gap-4">
        {[
          { label: "Total Enrollments", value: kpis?.totalEnrollments ?? 0 },
          { label: "Total Internships", value: kpis?.totalInternships ?? 0 },
          { label: "Missing Internships", value: kpis?.missingInternships ?? 0 },
          { label: "Reports to Review", value: kpis?.reportsWaitingReview ?? 0 },
        ].map((s) => (
          <Card key={s.label}>
            <CardContent className="pt-6 text-center">
              <p className="text-3xl font-bold">{s.value}</p>
              <p className="text-sm text-muted-foreground">{s.label}</p>
            </CardContent>
          </Card>
        ))}
      </div>

      {/* Charts */}
      <div className="grid grid-cols-2 gap-6">
        {/* Internship Status */}
        <Card>
          <CardHeader><CardTitle>Internship Status Distribution</CardTitle></CardHeader>
          <CardContent>
            {isEmpty(internshipStatusData) ? (
              <p className="text-center text-muted-foreground py-16 text-sm">No data yet.</p>
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <PieChart>
                  <Pie
                    data={internshipStatusData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="50%"
                    outerRadius={90}
                    labelLine={false}
                    label={renderPieLabel}
                  >
                    {internshipStatusData.map((entry, i) => <Cell key={i} fill={entry.color} />)}
                  </Pie>
                  <Tooltip /><Legend />
                </PieChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        {/* Report Status */}
        <Card>
          <CardHeader><CardTitle>Report Status Distribution</CardTitle></CardHeader>
          <CardContent>
            {isEmpty(reportStatusData) ? (
              <p className="text-center text-muted-foreground py-16 text-sm">No reports submitted yet.</p>
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <PieChart>
                  <Pie
                    data={reportStatusData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="50%"
                    outerRadius={90}
                    labelLine={false}
                    label={renderPieLabel}
                  >
                    {reportStatusData.map((entry, i) => <Cell key={i} fill={entry.color} />)}
                  </Pie>
                  <Tooltip /><Legend />
                </PieChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        {/* Course Distribution */}
        <Card>
          <CardHeader><CardTitle>Course Distribution</CardTitle></CardHeader>
          <CardContent>
            {isEmpty(courseData) ? (
              <p className="text-center text-muted-foreground py-16 text-sm">No data yet.</p>
            ) : (
              <ResponsiveContainer width="100%" height={250}>
                <BarChart data={courseData}>
                  <XAxis dataKey="course" /><YAxis allowDecimals={false} /><Tooltip />
                  <Bar dataKey="count" fill="hsl(230, 65%, 52%)" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        {/* Field Distribution */}
        <Card>
          <CardHeader><CardTitle>Internship Field Distribution</CardTitle></CardHeader>
          <CardContent>
            {isEmpty(fieldData) ? (
              <p className="text-center text-muted-foreground py-16 text-sm">No data yet.</p>
            ) : (
              <ResponsiveContainer width="100%" height={260}>
                <PieChart>
                  <Pie
                    data={fieldData}
                    dataKey="value"
                    nameKey="name"
                    cx="50%"
                    cy="50%"
                    outerRadius={90}
                    labelLine={false}
                    label={renderPieLabel}
                  >
                    {fieldData.map((entry, i) => <Cell key={i} fill={entry.color} />)}
                  </Pie>
                  <Tooltip /><Legend />
                </PieChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>

        {/* Top Companies */}
        <Card className="col-span-2">
          <CardHeader><CardTitle>Top Companies</CardTitle></CardHeader>
          <CardContent>
            {safeTopCompanies.length === 0 ? (
              <p className="text-center text-muted-foreground py-16 text-sm">No internship companies recorded yet.</p>
            ) : (
              <ResponsiveContainer width="100%" height={250}>
                <BarChart data={safeTopCompanies}>
                  <XAxis dataKey="companyName" /><YAxis allowDecimals={false} /><Tooltip />
                  <Bar dataKey="count" fill="hsl(142, 71%, 45%)" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
