package com.test.calc;
public class Calc {
 private final String s; private int i;
 private Calc(String s){this.s=s;}
 public static double eval(String s){Calc c=new Calc(s);double v=c.sum();if(c.i<s.length())throw new ArithmeticException();return v;}
 private boolean eat(String t){if(s.startsWith(t,i)){i+=t.length();return true;}return false;}
 private double sum(){double v=term();while(true){if(eat("+"))v+=term();else if(eat("−"))v-=term();else return v;}}
 private double term(){double v=unary();while(true){if(eat("×"))v*=unary();else if(eat("÷"))v/=unary();else return v;}}
 private double unary(){if(eat("−"))return -unary();double v=post();if(eat("^"))v=Math.pow(v,unary());return v;}
 private double post(){double v=atom();while(true){if(eat("%"))v/=100;else if(eat("!"))v=fact(v);else return v;}}
 private static double fact(double n){if(n<0||n!=Math.floor(n)||n>170)throw new ArithmeticException();double r=1;for(int k=2;k<=n;k++)r*=k;return r;}
 private double atom(){
  if(eat("(")){double v=sum();eat(")");return v;}
  if(eat("π"))return Math.PI;
  if(eat("√"))return Math.sqrt(atom());
  if(eat("sin"))return Math.sin(Math.toRadians(atom()));
  if(eat("cos"))return Math.cos(Math.toRadians(atom()));
  if(eat("tan"))return Math.tan(Math.toRadians(atom()));
  if(eat("log"))return Math.log10(atom());
  if(eat("ln"))return Math.log(atom());
  int a=i;while(i<s.length()&&(Character.isDigit(s.charAt(i))||s.charAt(i)=='.'))i++;
  return Double.parseDouble(s.substring(a,i));
 }
}
