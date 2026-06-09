import { Card, CardContent } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Settings } from "lucide-react";

export default function AdminRulesPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Rule Engine Parameters</h1>
        <p className="text-muted-foreground">Configure validation rules for internship compliance.</p>
      </div>
      <div className="grid gap-4 md:grid-cols-2">
        {[
          { title: "Minimum Working Days", value: "20", desc: "Minimum required working days per internship" },
          { title: "Max Same Company", value: "2", desc: "Maximum internships at the same organization" },
          { title: "First Year Restriction", value: "true", desc: "Block first-year students from internship" },
          { title: "Semester Gap", value: "1", desc: "Required gap between consecutive internships" },
          { title: "Public Holiday Exclusion", value: "true", desc: "Exclude public holidays from working days" },
          { title: "Engineer Presence Required", value: "true", desc: "Require a CS/CE engineer at the company" },
        ].map((rule) => (
          <Card key={rule.title}>
            <CardContent className="pt-6">
              <div className="flex items-start gap-3">
                <Settings className="h-5 w-5 text-primary mt-0.5" />
                <div className="flex-1 space-y-2">
                  <h3 className="font-medium">{rule.title}</h3>
                  <p className="text-sm text-muted-foreground">{rule.desc}</p>
                  <Input defaultValue={rule.value} className="max-w-[200px]" onChange={(e) => console.log("API: updateRule()", { rule: rule.title, value: e.target.value })} />
                </div>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>
    </div>
  );
}
