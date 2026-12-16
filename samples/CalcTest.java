public class CalcTest{public static void main(String[] a){
 String[] s={"2+3×4","(2+3)×4","10÷4−1","2^3^2","−3^2","√(16)+5!","50%","sin(30)","log(1000)","π×2"};
 double[] w={14,20,1.5,512,-9,124,0.5,0.5,3,6.283185307179586};
 for(int i=0;i<s.length;i++){double v=com.test.calc.Calc.eval(s[i]);System.out.println(s[i]+" = "+v);if(Math.abs(v-w[i])>1e-9)throw new AssertionError(s[i]);}
}}
