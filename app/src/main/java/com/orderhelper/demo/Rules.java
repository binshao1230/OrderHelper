package com.orderhelper.demo;
import java.util.*;
public final class Rules {
 public static List<String> evaluate(double fare,double pickup,double trip,double minFare,double minRate,double maxPickup,double minTrip,double maxTrip){
  double[] all={fare,pickup,trip,minFare,minRate,maxPickup,minTrip,maxTrip};
  for(double n:all) if(!Double.isFinite(n)||n<0) throw new IllegalArgumentException("请输入有效的非负数字");
  if(trip<=0||minTrip>maxTrip) throw new IllegalArgumentException("车程必须大于零，且最短车程不能超过最长车程");
  List<String> errors=new ArrayList<>();
  if(fare<minFare) errors.add("金额不足");
  if(fare/trip+1e-9<minRate) errors.add("每公里价格不足");
  if(pickup>maxPickup) errors.add("接驾距离过长");
  if(trip<minTrip||trip>maxTrip) errors.add("订单车程超出范围");
  return errors;
 }
}
