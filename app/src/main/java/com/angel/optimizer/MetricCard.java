package com.angel.optimizer;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;

/** Lightweight native visualization of a measured value, never a simulated gauge. */
final class MetricCard extends LinearLayout {
 final TextView value,detail; final ProgressBar bar;
 MetricCard(Context c,String title){super(c);setOrientation(VERTICAL);setPadding(dp(13),dp(11),dp(13),dp(11));GradientDrawable shape=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff202f45,0xff111e32});shape.setCornerRadius(dp(17));shape.setStroke(dp(1),0xff3d5068);setBackground(shape);TextView h=new TextView(c);h.setText(title);h.setTextSize(12);h.setTextColor(0xffb4c9dc);addView(h);value=new TextView(c);value.setText("—");value.setTextSize(22);value.setTextColor(0xfff4f9ff);value.setTypeface(Typeface.DEFAULT_BOLD);addView(value);detail=new TextView(c);detail.setTextSize(11);detail.setTextColor(0xffa1b9d0);addView(detail);bar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgressTintList(ColorStateList.valueOf(0xff65e9d1));bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff344959));LayoutParams p=new LayoutParams(-1,dp(10));p.setMargins(0,dp(7),0,0);addView(bar,p);bar.setVisibility(INVISIBLE);}
 void update(String main,String note,int percent){value.setText(main);detail.setText(note);bar.setVisibility(percent<0?INVISIBLE:VISIBLE);bar.setProgress(Math.max(0,Math.min(100,percent)));}
 private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
}
