import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.util.*;

public class HashiraSecretSharing {
    
    public static void main(String[] args) {
        try {
            String filename = "testcase.json";
            if (args.length > 0) {
                filename = args[0];
            }
            
            System.out.println("Reading from file: " + filename);
            BigInteger constantC = solveSecretSharingFromFile(filename);
            System.out.println("\n=== FINAL RESULT ===");
            System.out.println("C = " + constantC);
            System.out.println("\nFor polynomial f(x) = ax^n + bx^(n-1) + ... + C");
            System.out.println("The constant term C = " + constantC);
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static BigInteger solveSecretSharingFromFile(String filename) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(new File(filename));
        return processJsonData(root);
    }
    
    public static BigInteger processJsonData(JsonNode root) throws IOException {
        // Parse keys
        int n = root.get("keys").get("n").asInt();
        int k = root.get("keys").get("k").asInt();
        
        System.out.println("n (total roots): " + n);
        System.out.println("k (min roots needed): " + k);
        System.out.println("Polynomial degree: " + (k-1));
        System.out.println("Polynomial form: f(x) = a" + (k-1) + "x^" + (k-1) + " + a" + (k-2) + "x^" + (k-2) + " + ... + C");
        System.out.println("Goal: Find the constant term C using Lagrange interpolation\n");
        
        // Parse and convert roots
        List<Point> points = new ArrayList<>();
        
        Iterator<String> fieldNames = root.fieldNames();
        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();
            if (!fieldName.equals("keys")) {
                JsonNode point = root.get(fieldName);
                int x = Integer.parseInt(fieldName);
                int base = Integer.parseInt(point.get("base").asText());
                String value = point.get("value").asText();
                
                BigInteger y = convertFromBase(value, base);
                points.add(new Point(BigInteger.valueOf(x), y));
                
                System.out.println("Point " + x + ": base=" + base + ", value=" + value + " -> " + y);
            }
        }
        
        // Sort points by x-coordinate for consistency
        points.sort(Comparator.comparing(p -> p.x));
        
        // Take first k points for interpolation
        List<Point> selectedPoints = points.subList(0, k);
        System.out.println("\nUsing points for interpolation:");
        for (Point p : selectedPoints) {
            System.out.println("(" + p.x + ", " + p.y + ")");
        }
        
        BigInteger constantC = lagrangeInterpolationAtZero(selectedPoints);
        
        return constantC;
    }
    
    public static BigInteger convertFromBase(String value, int base) {
        BigInteger result = BigInteger.ZERO;
        BigInteger baseBI = BigInteger.valueOf(base);
        
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int digit;
            
            if (c >= '0' && c <= '9') {
                digit = c - '0';
            } else if (c >= 'a' && c <= 'z') {
                digit = c - 'a' + 10;
            } else if (c >= 'A' && c <= 'Z') {
                digit = c - 'A' + 10;
            } else {
                throw new IllegalArgumentException("Invalid character: " + c);
            }
            
            if (digit >= base) {
                throw new IllegalArgumentException("Digit " + digit + " is not valid for base " + base);
            }
            
            result = result.multiply(baseBI).add(BigInteger.valueOf(digit));
        }
        
        return result;
    }
    
    // Lagrange interpolation to find f(0) = C (constant term)
    public static BigInteger lagrangeInterpolationAtZero(List<Point> points) {
        BigInteger constantC = BigInteger.ZERO;
        
        System.out.println("Performing Lagrange interpolation to find C = f(0):");
        System.out.println("Formula: f(0) = Σ yi * Π(j≠i) (-xj) / (xi - xj)\n");
        
        for (int i = 0; i < points.size(); i++) {
            Point pi = points.get(i);
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;
            
            System.out.println("Term " + (i+1) + ": y" + i + " = " + pi.y);
            
            for (int j = 0; j < points.size(); j++) {
                if (i != j) {
                    Point pj = points.get(j);
                    // For f(0): numerator *= (0 - x_j) = -x_j
                    // denominator *= (x_i - x_j)
                    numerator = numerator.multiply(pj.x.negate());
                    denominator = denominator.multiply(pi.x.subtract(pj.x));
                    
                    System.out.println("  * (0 - " + pj.x + ") / (" + pi.x + " - " + pj.x + ")");
                }
            }
            
            // Calculate yi * (numerator / denominator)
            // Since we're working with integers, we need to be careful about division
            BigInteger term = pi.y.multiply(numerator);
            if (!term.remainder(denominator).equals(BigInteger.ZERO)) {
                // Use rational arithmetic or extended precision if needed
                System.err.println("Warning: Non-integer division detected. Result may not be exact.");
            }
            term = term.divide(denominator);
            
            System.out.println("  Lagrange basis at 0: " + numerator + "/" + denominator + " = " + numerator.divide(denominator));
            System.out.println("  Term contribution: " + pi.y + " * " + numerator.divide(denominator) + " = " + term);
            
            constantC = constantC.add(term);
        }
        
        System.out.println("\n=== CONSTANT TERM FOUND ===");
        System.out.println("C = " + constantC);
        return constantC;
    }
    
    static class Point {
        BigInteger x, y;
        
        Point(BigInteger x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }
}