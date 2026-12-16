package com.test.calc;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import java.math.*;

public class MainActivity extends Activity {
 private String e=""; private TextView expr,result;
 @Override protected void onCreate(Bundle b){
  super.onCreate(b); setContentView(R.layout.main);
  expr=findViewById(R.id.expr); result=findViewById(R.id.result);
  LinearLayout keys=findViewById(R.id.keys);
  String[] rows={"sin cos tan log ln","( ) ^ √ !","C ⌫ % π ÷","7 8 9 ×","4 5 6 −","1 2 3 +","00 0 . ="};
  for(String r:rows){
   LinearLayout row=new LinearLayout(this);
   keys.addView(row,new LinearLayout.LayoutParams(-1,0,1));
   for(String k:r.split(" ")){
    Button x=new Button(this); x.setText(k); x.setAllCaps(false); x.setTextSize(18);
    x.setBackgroundResource(R.drawable.key); x.setTextColor(0xFFFFFFFF);
    if(k.equals("=")){x.getBackground().mutate().setTint(0xFFFFFFFF);x.setTextColor(0xFF000000);}
    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1); p.setMargins(4,4,4,4);
    row.addView(x,p); x.setOnClickListener(v->press(k));
   }
  }
 }
 private void press(String k){
  if(k.equals("C"))e="";
  else if(k.equals("⌫")){if(!e.isEmpty())e=e.substring(0,e.length()-1);}
  else if(k.equals("=")){String r=value();if(!r.isEmpty())e=r.replace('-','−');else if(!e.isEmpty()){result.setText("خطأ");return;}}
  else e+=k.matches("sin|cos|tan|log|ln|√")?k+"(":k;
  expr.setText(e); result.setText(value());
 }
 private String value(){
  try{double v=Calc.eval(e);if(Double.isNaN(v)||Double.isInfinite(v))return "";
   if(Math.abs(v)<1e-12)return "0";
   return new BigDecimal(v).round(new MathContext(12)).stripTrailingZeros().toPlainString();
  }catch(Exception x){return "";}
 }
}
