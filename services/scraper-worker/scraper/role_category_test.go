package scraper

import "testing"

func TestClassifyRoleCategory(t *testing.T) {
	cases := []struct {
		title string
		want  RoleCategory
	}{
		{"Software Engineer, New Grad", RoleCategorySoftware},
		{"Backend Engineer I", RoleCategorySoftware},
		{"Quantitative Trader", RoleCategoryQuant},
		{"Quantitative Developer", RoleCategoryQuant},
		{"Algorithmic Trading Analyst", RoleCategoryQuant},
		{"Hardware Engineer", RoleCategoryHardware},
		{"FPGA Engineer", RoleCategoryHardware},
		{"Software Engineer, Embedded", RoleCategorySoftware},
		{"Product Manager", RoleCategoryProduct},
		{"Technical Program Manager", RoleCategoryProduct},
		{"Account Executive", RoleCategorySales},
		{"Sales Development Representative", RoleCategorySales},

		// Real titles from the live "SWE only" view that are not software —
		// Software has to say so; everything else is Other.
		{"Logistics Operations New College Grad- Bachelor's/Master's (Tracy, CA)", RoleCategoryOther},
		{"Asset Protection Representative", RoleCategoryOther},
		{"Manufacturing Engineer I, New College Grad- Bachelor's (Austin, TX)", RoleCategoryOther},
		{"Intern Engineer - Summer 2027", RoleCategoryOther},
		{"Analytics Intern", RoleCategoryOther},
		{"2026 Financial Analyst I, AD&S", RoleCategoryOther},
		{"Test Engineering Intern, MS - Summer 2027", RoleCategoryOther},
		{"Communications Intern - Summer 2027", RoleCategoryOther},
		{"New Grad 2027 - Advisor Licensing Program", RoleCategoryOther},

		// ...and the ones that are.
		{"Machine Learning Software Engineer 1", RoleCategorySoftware},
		{"Junior Software Engineer", RoleCategorySoftware},
		{"Research Scientist, ML Systems - PhD New College Grad 2026", RoleCategoryDataML},
		{"Software Engineering Intern, NCCL - 2026", RoleCategorySoftware},
		{"IT Intern Application Development", RoleCategorySoftware},
		{"Security Engineer, New Grad", RoleCategorySecurity},
		{"Data Engineer I", RoleCategoryDataML},
		{"Data Scientist Intern", RoleCategoryDataML},
		{"Applied AI Engineer Intern", RoleCategoryDataML},
		{"Cybersecurity Intern", RoleCategorySecurity},
		{"Cloud Security Intern", RoleCategorySecurity},
		{"Information Technology Intern", RoleCategoryIT},
		{"IT Support Intern", RoleCategoryIT},
		{"Make it happen intern", RoleCategoryOther},
		{"Cyber Software Engineer Intern", RoleCategorySoftware},
		{"Platform Engineer I", RoleCategorySoftware},
	}

	for _, tc := range cases {
		t.Run(tc.title, func(t *testing.T) {
			if got := ClassifyRoleCategory(tc.title); got != tc.want {
				t.Errorf("ClassifyRoleCategory(%q) = %q, want %q", tc.title, got, tc.want)
			}
		})
	}
}
