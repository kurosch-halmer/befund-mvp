
package com.example.befund.controller;

import com.example.befund.util.ClinicalCalculators;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/calc")
public class CalcController {

    @GetMapping("/bsa")
    public ResponseEntity<?> bsa(@RequestParam double heightCm, @RequestParam double weightKg) {
        double bsa = ClinicalCalculators.bsaMosteller(heightCm, weightKg);
        double bmi = ClinicalCalculators.bmi(heightCm, weightKg);
        return ResponseEntity.ok(Map.of("bsa", round(bsa), "bmi", round(bmi)));
    }

    @GetMapping("/egfr")
    public ResponseEntity<?> egfr(@RequestParam double creatinineMgDl,
                                  @RequestParam int age,
                                  @RequestParam boolean female) {
        double egfr = ClinicalCalculators.egfrCkdEpi2021(creatinineMgDl, age, female);
        return ResponseEntity.ok(Map.of("egfr", round(egfr), "stage", ClinicalCalculators.ckdStageFromEgfr(egfr)));
    }

    private static double round(double v) { return Math.round(v * 10.0) / 10.0; }
}
