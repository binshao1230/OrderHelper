package com.orderhelper.demo;
import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import java.util.*;
import java.util.regex.*;
public class MainActivity extends Activity {
 EditText fare,pickup,trip,minFare,minRate,maxPickup,minTrip,maxTrip; TextView result,raw; Switch speak; LinearLayout root; TextToSpeech tts; boolean voiceReady; TextRecognizer recognizer; WindowManager wm; LinearLayout overlay; TextView overlayText; String last="等待筛选"; boolean busy;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b); recognizer=TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
  tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS && tts!=null) voiceReady=tts.setLanguage(Locale.SIMPLIFIED_CHINESE)>=0;});
  ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); root=new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(20),dp(48),dp(20),dp(32)); scroll.addView(root); setContentView(scroll);
  title("订单筛选助手 · 0.2.2"); label("自动模式：达标点抢单，不达标点不抢，字段不完整时等待。也可手动导入截图。");
  button("选择订单截图（OCR）",v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,10);});
  raw=label("尚未导入截图"); fare=field("订单金额（元）", "");pickup=field("接驾距离（公里）", "");trip=field("订单车程（公里）", "");
  title("筛选条件"); android.content.SharedPreferences p=getPreferences(0);
  minFare=field("最低金额（元）",p.getString("minFare","30"));minRate=field("最低每公里价格（元）",p.getString("minRate","1.5"));maxPickup=field("最大接驾距离（公里）",p.getString("maxPickup","3"));minTrip=field("最短车程（公里）",p.getString("minTrip","10"));maxTrip=field("最长车程（公里）",p.getString("maxTrip","100"));
  speak=new Switch(this);speak.setText("合格时语音提醒");speak.setChecked(p.getBoolean("voice",true));root.addView(speak);
  button("保存条件并开启自动抢单", v -> chooseDriver());
  button("停止自动抢单", v -> {
      p.edit().putBoolean("auto", false).apply();
      result.setText("自动抢单已停止");
  });
  button("核对数据并筛选",v->evaluate());result=label(last);result.setTextSize(18);
  button("开启结果悬浮窗",v->showOverlay());button("关闭悬浮窗",v->closeOverlay());
  label("单价 = 订单金额 ÷ 订单车程，不含接驾里程。悬浮窗仅显示上次筛选结果，应用进程退出时关闭。"); receive(getIntent());
 }
 void chooseDriver() {
     try {
         Rules.evaluate(1, 0, 1, n(minFare), n(minRate), n(maxPickup), n(minTrip), n(maxTrip));
     } catch (IllegalArgumentException e) {
         result.setText("请检查筛选条件");
         return;
     }
     Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
     java.util.TreeMap<String,String> choices = new java.util.TreeMap<>();
     for (android.content.pm.ResolveInfo info : getPackageManager().queryIntentActivities(launcher, 0)) {
         String name = info.loadLabel(getPackageManager()).toString();
         if (name.contains("司机") || name.contains("车主") || name.contains("即时") || name.contains("及时")) {
             String pkg = info.activityInfo.packageName;
             choices.put(name + "\n" + pkg, pkg);
         }
     }
     if (choices.isEmpty()) {
         result.setText("手机上未找到司机端，请先安装即时司机极速版。");
         return;
     }
     String[] names = choices.keySet().toArray(new String[0]);
     new android.app.AlertDialog.Builder(this).setTitle("选择即时司机极速版")
         .setItems(names, (dialog, index) -> {
             getPreferences(0).edit().putString("minFare",s(minFare)).putString("minRate",s(minRate))
                 .putString("maxPickup",s(maxPickup)).putString("minTrip",s(minTrip))
                 .putString("maxTrip",s(maxTrip)).putString("driverPackage",choices.get(names[index]))
                 .putBoolean("auto",true).apply();
             result.setText("已保存，请开启“订单助手自动筛选”，然后打开司机端等待弹单。");
             startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
         }).show();
 }
 void title(String s){TextView t=label(s);t.setTextSize(23);t.setTextColor(Color.rgb(20,65,90));}
 TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(15);t.setPadding(0,dp(7),0,dp(7));root.addView(t);return t;}
 EditText field(String name,String value){label(name);EditText e=new EditText(this);e.setSingleLine();e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);e.setText(value);e.setHint("请输入");root.addView(e);return e;}
 void button(String name,View.OnClickListener l){Button b=new Button(this);b.setText(name);b.setOnClickListener(l);root.addView(b);}
 String s(EditText e){return e.getText().toString().trim();} double n(EditText e){return Double.parseDouble(s(e));}
 void evaluate(){if(busy){Toast.makeText(this,"请等待截图识别结束",Toast.LENGTH_SHORT).show();return;}try{double a=n(fare),b=n(pickup),c=n(trip);List<String> errs=Rules.evaluate(a,b,c,n(minFare),n(minRate),n(maxPickup),n(minTrip),n(maxTrip));getPreferences(0).edit().putString("minFare",s(minFare)).putString("minRate",s(minRate)).putString("maxPickup",s(maxPickup)).putString("minTrip",s(minTrip)).putString("maxTrip",s(maxTrip)).putBoolean("voice",speak.isChecked()).apply();boolean ok=errs.isEmpty();last=(ok?"符合条件":"不符合："+android.text.TextUtils.join("、",errs))+String.format(Locale.CHINA,"\n¥%.2f · %.2f 元/公里",a,a/c);result.setTextColor(ok?0xff137844:0xffa03429);result.setText(last);if(overlayText!=null)overlayText.setText(last);if(ok&&speak.isChecked()&&voiceReady)tts.speak("发现符合条件的订单，金额"+a+"元",TextToSpeech.QUEUE_FLUSH,null,"order");}catch(Exception ex){last="请检查输入："+(ex instanceof NumberFormatException?"有空白或无效数字":ex.getMessage());result.setTextColor(0xffa03429);result.setText(last);if(overlayText!=null)overlayText.setText(last);}}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);receive(i);}
 void receive(Intent i){if(Intent.ACTION_SEND.equals(i.getAction())){Uri u=i.getParcelableExtra(Intent.EXTRA_STREAM);if(u!=null)ocr(u);}}
 @Override protected void onActivityResult(int req,int code,Intent data){super.onActivityResult(req,code,data);if(req==10&&code==RESULT_OK&&data!=null&&data.getData()!=null)ocr(data.getData());}
 void ocr(Uri u){if(busy)return;busy=true;fare.setText("");pickup.setText("");trip.setText("");last="新截图待核对";result.setText(last);if(overlayText!=null)overlayText.setText(last);raw.setText("识别中…");try{recognizer.process(InputImage.fromFilePath(this,u)).addOnSuccessListener(this,t->{busy=false;String x=t.getText();raw.setText("OCR 原文（请核对）：\n"+x);extract(x);}).addOnFailureListener(this,e->{busy=false;raw.setText("识别失败，请手动输入："+e.getMessage());});}catch(Exception e){busy=false;raw.setText("无法读取图片，请手动输入");}}
 void extract(String x){String z=x.replace('：',':').replace('．','.');String num="([0-9]+(?:\\.[0-9]+)?)";setUnique(fare,z,"(?:预估收入|预计收入|订单金额|预估车费|车费|订单收入|金额)\\s*[:：]?\\s*[¥￥]?\\s*"+num+"\\s*(?:元)?", "[¥￥]\\s*"+num);setUnique(pickup,z,"(?:接驾距离|接驾|距乘客|距上车点)\\s*[:：]?\\s*"+num+"\\s*(?:公里|千米|km)",null);setUnique(trip,z,"(?:订单车程|行程距离|送驾距离|送驾|订单距离|行程|车程)\\s*[:：]?\\s*"+num+"\\s*(?:公里|千米|km)",null);}
 void setUnique(EditText e,String text,String regex,String fallback){Set<String> values=new LinkedHashSet<>();Matcher m=Pattern.compile(regex,Pattern.CASE_INSENSITIVE).matcher(text);while(m.find())values.add(m.group(1));if(values.isEmpty()&&fallback!=null){m=Pattern.compile(fallback).matcher(text);while(m.find())values.add(m.group(1));}if(values.size()==1)e.setText(values.iterator().next());}
 void showOverlay(){if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));Toast.makeText(this,"授权后返回并再次点击开启",Toast.LENGTH_LONG).show();return;}if(overlay!=null)return;wm=(WindowManager)getSystemService(WINDOW_SERVICE);LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(12),dp(8),dp(12),dp(8));panel.setBackgroundColor(0xed193847);overlayText=new TextView(this);overlayText.setTextColor(Color.WHITE);overlayText.setText(last);panel.addView(overlayText);Button close=new Button(this);close.setText("关闭");close.setOnClickListener(v->closeOverlay());panel.addView(close);WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(230),-2,android.os.Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.TOP|Gravity.END;lp.y=dp(100);try{wm.addView(panel,lp);overlay=panel;}catch(Exception e){overlayText=null;Toast.makeText(this,"悬浮窗开启失败",Toast.LENGTH_SHORT).show();}}
 void closeOverlay(){if(overlay!=null){try{wm.removeView(overlay);}catch(Exception ignored){}overlay=null;overlayText=null;}}
 @Override protected void onDestroy(){closeOverlay();if(tts!=null){tts.stop();tts.shutdown();}if(recognizer!=null)recognizer.close();super.onDestroy();}
}
