
package com.example.befund.util;

public class ClinicalCalculators {

    public static double bsaMosteller(double heightCm, double weightKg) {
        return Math.sqrt((heightCm * weightKg) / 3600.0);
    }

    public static double bmi(double heightCm, double weightKg) {
        double h = heightCm / 100.0;
        return weightKg / (h * h);
    }

    public static double egfrCkdEpi2021(double creatinineMgDl, int age, boolean sexFemale) {
        double kappa = sexFemale ? 0.7 : 0.9;
        double alpha = sexFemale ? -0.241 : -0.302;
        double min = Math.min(creatinineMgDl / kappa, 1.0);
        double max = Math.max(creatinineMgDl / kappa, 1.0);
        double sexFactor = sexFemale ? 1.012 : 1.0;
        return 142.0 * Math.pow(min, alpha) * Math.pow(max, -1.200) * Math.pow(0.9938, age) * sexFactor;
    }

    public static String ckdStageFromEgfr(double egfr) {
        if (egfr >= 90) return "G1";
        if (egfr >= 60) return "G2";
        if (egfr >= 45) return "G3a";
        if (egfr >= 30) return "G3b";
        if (egfr >= 15) return "G4";
        return "G5";
    }
}
