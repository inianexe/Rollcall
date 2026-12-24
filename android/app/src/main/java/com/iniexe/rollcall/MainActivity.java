package com.iniexe.rollcall;

import android.annotation.SuppressLint;
import android.animation.Animator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private String selectedSemesterKey = "";
    // Match Activity.getPreferences() when the application ID differs from the Java package.
    static android.content.SharedPreferences preferences(android.content.Context context) {
        String name = new android.content.ComponentName(context, MainActivity.class).getShortClassName();
        return context.getSharedPreferences(name.startsWith(".") ? name.substring(1) : name,
                android.content.Context.MODE_PRIVATE);
    }

    private static final int REMINDER_PERMISSION_REQUEST = 7301;
    private static final int ONBOARDING_NOTIFICATION_REQUEST = 7302;
    private static final int PROFILE_PHOTO_REQUEST = 7303;
    private static final String CONNECTED_KEY = "mycamu_connected";
    private static final String MYCAMU_CONSENT_KEY = "mycamu_data_access_consent";
    private static final String DARK_KEY = "dark_theme";
    private static final String DARK_PALETTE_KEY = "dark_palette";
    private static final String COLOR_THEME_KEY = "color_theme";
    private static final String CUSTOM_ACCENT_KEY = "custom_accent_color";
    private static final String ONBOARDING_STARTED_KEY = "onboarding_started";
    private static final String DISPLAY_NAME_KEY = "display_name";
    private static final String PROFILE_SETUP_COMPLETED_KEY = "profile_setup_completed";
    private static final String NOTIFICATION_PERMISSION_DENIED_KEY = "notification_permission_denied";
    private static final String ACADEMIC_RECORDS_KEY = "kct_academic_records";
    private static final String INTERNAL_MARKS_KEY = "kct_internal_marks";
    private static final String ACADEMIC_UPDATED_KEY = "kct_academic_updated_at";
    private static final String UPCOMING_EXAM_KEY = "kct_upcoming_exam";
    private static final String UPCOMING_EXAMS_KEY = "kct_upcoming_exams";
    private static final String EXAM_SCHEDULE_CHECKED_KEY = "kct_exam_schedule_checked_at";
    static final String EXTRA_WIDGET_DESTINATION = "widget_destination";
    private int INK, MUTED, CANVAS, GREEN, AMBER, RED, SURFACE, BORDER, SECONDARY, TRACK, BUTTON, BUTTON_TEXT;
    private int HIGHLIGHT, HERO, HERO_TEXT, HERO_MUTED;
    private Typeface appTypeface, appBoldTypeface;
    private ThemeTypography themeTypography;
    private static final String HOME = "https://www.mycamu.co.in/v2/attendance";
    private static final String CAMU_SIGNED_IN = "!!localStorage.getItem('ngStorage-progressionData')"
            + "&&!Array.from(document.querySelectorAll('input[type=password]')).some(function(e){return e.getClientRects().length>0&&getComputedStyle(e).visibility==='visible'})";
    private static final long AUTO_SYNC_INTERVAL_MS = 30_000L;
    private static final long ACADEMIC_SYNC_INTERVAL_MS = 15 * 60_000L;
    private static final long CLASS_LOG_SYNC_INTERVAL_MS = 60_000L;
    private static final long SIGN_IN_CHECK_INTERVAL_MS = 4_000L;
    private static final long WEB_PAGE_CHECK_INTERVAL_MS = 4_000L;
    private static final long RESULT_POLL_INTERVAL_MS = 400L;
    private static final long SYNC_TIMEOUT_MS = 120_000L;
    private static final int MAX_RESULT_POLLS = 300;
    private static final String START_SYNC = "(function(includeAcademic,includeHistory){"
            + "window.__rollcallAttendanceResult={state:'loading'};"
            + "try{"
            + "if(Array.from(document.querySelectorAll('input[type=password]')).some(function(e){return e.getClientRects().length>0&&getComputedStyle(e).visibility==='visible'})){window.__rollcallAttendanceResult={state:'auth'};return 'auth';}"
            + "var programRaw=localStorage.getItem('ngStorage-progressionData');"
            + "var programs=programRaw?JSON.parse(programRaw):null;"
            + "if(!programs||!programs.length){window.__rollcallAttendanceResult={state:'profile'};return 'profile';}"
            + "var p=programs.find(function(x){return x&&(x.IsCurrent===true||x.isCurrent===true||x.IsActive===true||x.isActive===true);})||programs[0];"
            + "var body={InId:p.InId,PrID:p.PrID,CrID:p.CrID,DeptID:p.DeptID,SemID:p.SemID,AcYr:p.AcYr,SecID:p.SecID,CmProgID:p._id,StuID:p.StuID,isFE:!!p.isFE,isForWeb:true,isFrAbLg:true};"
            + "function reason(e){var m=e&&e.message||'';if(m==='auth')return 'sign-in expired';if(m==='shape')return 'unexpected response';var status=m.match(/^http:(\\d+)(?::([a-z_]+))?$/);if(status)return 'HTTP '+status[1]+(status[2]?' · '+status[2].replace(/_/g,' '):'');if(e&&e.name==='AbortError')return 'request timed out';return 'network error';}function postJson(path,payload){var controller=new AbortController(),timer=setTimeout(function(){controller.abort();},10000);return fetch(path,{method:'POST',credentials:'same-origin',redirect:'error',cache:'no-store',signal:controller.signal,headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)}).then(function(r){if(r.status===401||r.status===403)throw new Error('auth');if(path==='/api/Timetable/get'&&r.status===500)return r.text().then(function(body){var message='';try{var failure=JSON.parse(body||'{}');message=String(failure.output&&failure.output.errors&&failure.output.errors.message||failure.errorMessage||failure.statusMessage||failure.message||'').toLowerCase();}catch(_){}if(message.indexOf('no classes scheduled')>=0||message.indexOf('no classes found')>=0||message.indexOf('no timetable data')>=0||message.indexOf('no timetable found')>=0||message.indexOf('no schedule found')>=0||message.indexOf('timetable is empty')>=0||message.indexOf('no data were found')>=0)return {__rollcallNoSchedule:true};var category=message.indexOf('unauthor')>=0||message.indexOf('session')>=0||message.indexOf('login')>=0?'auth_error':message.indexOf('invalid')>=0||message.indexOf('missing')>=0||message.indexOf('undefined')>=0||message.indexOf('cannot read')>=0?'provider_data_error':'server_error';throw new Error('http:500:'+category);});if(!r.ok)throw new Error('http:'+r.status);return r.json();}).finally(function(){clearTimeout(timer);});}"
            + "function text(v){if(typeof v==='string'||typeof v==='number')return String(v).slice(0,160);if(v&&typeof v==='object')return String(v.Name||v.Nm||v.name||'').slice(0,160);return '';}"
            + "var timetablePromise=Promise.resolve({state:'cached',rows:window.__rollcallTimetableRows||[]}),leavePromise=Promise.resolve({state:'skipped'});"
            + "if(includeAcademic){var today=new Date(),weekStart=new Date(today);weekStart.setHours(0,0,0,0);weekStart.setDate(today.getDate()-today.getDay());var weekEnd=new Date(weekStart);weekEnd.setDate(weekStart.getDate()+6);var nextStart=new Date(weekStart);nextStart.setDate(weekStart.getDate()+7);var nextEnd=new Date(weekStart);nextEnd.setDate(weekStart.getDate()+13);function ymd(d){return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');}"
            + "var fullKey=[p.StuID,p.AcYr,p.SemID].join('|'),semesterStart=String(p.progstdt||p.AcyrFrDt||'').slice(0,10),semesterEnd=String(p.AcyrToDt||'').slice(0,10),fullSemester=window.__rollcallFullTimetableKey!==fullKey&&/^\\d{4}-\\d{2}-\\d{2}$/.test(semesterStart)&&/^\\d{4}-\\d{2}-\\d{2}$/.test(semesterEnd)&&Date.parse(semesterEnd)>Date.parse(semesterStart)&&Date.parse(semesterEnd)-Date.parse(semesterStart)<370*86400000;var timetableBody=Object.assign({},body,{start:ymd(weekStart),end:ymd(weekEnd),schdlTyp:'showCurWeek',isShowCancelledPeriod:true,isFromTt:true});"
            + "timetablePromise=Promise.allSettled((fullSemester?[Object.assign({},timetableBody,{start:semesterStart,end:semesterEnd})]:[timetableBody,Object.assign({},timetableBody,{start:ymd(nextStart),end:ymd(nextEnd)})]).map(function(req){return postJson('/api/Timetable/get',req);})).then(function(results){var coverageKnown=results.every(function(x){return x.status==='fulfilled';}),responses=results.filter(function(x){return x.status==='fulfilled'&&x.value&&!x.value.__rollcallNoSchedule;}).map(function(x){return x.value;});if(!coverageKnown)throw results.find(function(x){return x.status==='rejected';}).reason;var valid=results.some(function(x){return x.status==='fulfilled'&&x.value&&x.value.__rollcallNoSchedule;}),rows=[];function camuTime(v){if(v==null)return NaN;if(typeof v==='number')return v;var s=String(v).trim(),m=s.match(/^(\\d{4})-(\\d{2})-(\\d{2})(?:[T ](\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.(\\d+))?)?(Z|([+-])(\\d{2}):?(\\d{2}))?)?$/i);if(m){var utcWall=!m[8]||m[8].toUpperCase()==='Z'||(m[9]&&Number(m[10])===0&&Number(m[11])===0);if(utcWall){var ms=m[7]?Number((m[7]+'00').slice(0,3)):0;return new Date(Number(m[1]),Number(m[2])-1,Number(m[3]),Number(m[4]||0),Number(m[5]||0),Number(m[6]||0),ms).getTime();}}return Date.parse(s);}function add(items,isEvent){if(!Array.isArray(items))return;items.forEach(function(e){if(!e||typeof e!=='object')return;var start=camuTime(e.start||e.eventDate||'');var end=camuTime(e.end||e.start||'');if(!Number.isFinite(start))return;var allDay=!!e.allDay||isEvent;var kind=text(e.type||e.eTy)||(isEvent?'event':'class');rows.push({id:text(e._id||e.id||e.PeriodId)||text(e.SubCd)+'_'+start,code:text(e.SubCd),name:text(e.SubNa||e.title)||'Class',staff:text(e.StaffNm),location:text(e.LocBtch),kind:kind,startsAt:start,endsAt:Number.isFinite(end)?end:start,allDay:allDay,cancelled:/critical|cancel/i.test(kind+' '+text(e.className))});});}responses.forEach(function(r){var groups=r&&r.output&&r.output.data;if(!Array.isArray(groups)||!Array.isArray(groups[0])||!Array.isArray(groups[1])){coverageKnown=false;return;}valid=true;add(groups[0],false);add(groups[1],false);add(groups[2],true);});if(!valid||!coverageKnown)throw new Error('shape');window.__rollcallTimetableRows=rows;if(fullSemester)window.__rollcallFullTimetableKey=fullKey;return {state:'ready',rows:rows,coverageKnown:coverageKnown,fullSemester:fullSemester,windowStart:ymd(weekStart),windowEnd:ymd(nextEnd)};}).catch(function(e){return {state:'error',reason:reason(e)};});"
            + "leavePromise=postJson('/api/Leave/getAllleave/',{StuID:p.StuID,isFrmReact:true}).then(function(r){var values=r&&r.output&&r.output.data;if(!Array.isArray(values))throw new Error('shape');"
            + "function periodId(v){if(typeof v==='string'||typeof v==='number')return String(v);if(v&&typeof v==='object')return String(v._id||v.id||v.periodId||v.PeriodId||v.PeriodID||v.PerID||'');return '';}function periodNo(v){if(v&&typeof v==='object'){var keys=['PeriodNo','periodNo','period_no','PeriodNumber','periodNumber','period_number','PerNo','perNo','per_no','Period','period','PNo','pNo','Sequence','sequence','SeqNo','seqNo'];for(var k=0;k<keys.length;k++){if(v[keys[k]]!=null){v=v[keys[k]];break;}}}var m=String(v==null?'':v).match(/^\\s*(?:period|per|p)?\\s*([1-9]\\d*)\\s*$/i);return m?Number(m[1]):0;}"
            + "var rows=values.map(function(e){var raw=e.periods,list=Array.isArray(raw)?raw:(raw==null||raw===''||Number(raw)===0?[]:[raw]),count=Array.isArray(raw)?raw.length:(typeof raw==='number'?raw:(raw==null||raw===''?0:list.length)),ids=[],numbers=[],semId=text(e.SemID||e.SemId||e.SemesterID||e.SemesterId||e.semId||e.semID||e.semesterId||e.sem_id),acYr=text(e.AcYr||e.AcademicYr||e.AcademicYear||e.acYr||e.academicYear||e.academic_year);list.forEach(function(v){var id=periodId(v),n=periodNo(v);if(id&&ids.indexOf(id)<0)ids.push(id);if(n>0&&n<=24&&numbers.indexOf(n)<0)numbers.push(n);});numbers.sort(function(a,b){return a-b;});return{id:text(e._id||e.refId),type:text(e.LvTy)||'Leave',status:text(e.Stus)||'Unknown',startsAt:Date.parse(e.start||''),endsAt:Date.parse(e.end||e.start||''),periods:count,periodIds:ids,periodNumbers:numbers,semId:semId,acYr:acYr,currentSemester:!!(semId||acYr)&&(!semId||String(semId)===String(p.SemID))&&(!acYr||String(acYr)===String(p.AcYr)),semesterKnown:!!(semId||acYr),fullDay:!ids.length&&!numbers.length};}).filter(function(e){return e.startsAt>0;});var dayKeys=[],dayContexts={};rows.forEach(function(item){if(!item.fullDay&&!item.periodIds.length&&!item.periodNumbers.length)return;var first=new Date(item.startsAt),last=new Date(item.endsAt>0?item.endsAt:item.startsAt);first.setHours(0,0,0,0);last.setHours(0,0,0,0);for(var day=new Date(first),count=0;day<=last&&count<31;day.setDate(day.getDate()+1),count++){var key=ymd(day);if(dayKeys.indexOf(key)<0)dayKeys.push(key);if(!dayContexts[key])dayContexts[key]={semId:item.semId,acYr:item.acYr};}});"
            + "return Promise.all(dayKeys.map(function(key){var context=dayContexts[key]||{},dayBody=Object.assign({},timetableBody,{start:key,end:key});if(context.semId)dayBody.SemID=context.semId;if(context.acYr)dayBody.AcYr=context.acYr;delete dayBody.schdlTyp;return postJson('/api/Timetable/get',dayBody).then(function(response){var groups=response&&response.output&&response.output.data;if(!Array.isArray(groups))return {date:key,slots:[]};var slots=[];[groups[0],groups[1]].forEach(function(part){if(!Array.isArray(part))return;part.forEach(function(e){if(!e||typeof e!=='object')return;var id=String(e.PeriodId||e.PeriodID||e.PerID||e.periodId||''),startsAt=Date.parse(e.start||e.eventDate||'');if(!Number.isFinite(startsAt))return;slots.push({periodId:id,startsAt:startsAt,endsAt:Date.parse(e.end||''),name:text(e.SubNa||e.title)||'Class',code:text(e.SubCd)});});});slots.sort(function(a,b){return a.startsAt-b.startsAt;});return {date:key,slots:slots};}).catch(function(){return {date:key,slots:[]};});})).then(function(days){var schedules={};days.forEach(function(day){schedules[day.date]=day.slots;});rows.forEach(function(item){var details=[],mapped=[];var first=new Date(item.startsAt),last=new Date(item.endsAt>0?item.endsAt:item.startsAt);first.setHours(0,0,0,0);last.setHours(0,0,0,0);for(var day=new Date(first),count=0;day<=last&&count<31;day.setDate(day.getDate()+1),count++){var key=ymd(day),slots=schedules[key]||[];slots.forEach(function(slot,index){var chosen=item.fullDay||(item.periodIds.length?item.periodIds.indexOf(slot.periodId)>=0:item.periodNumbers.indexOf(index+1)>=0);if(chosen){mapped.push(index+1);details.push({period:index+1,date:key,time:new Date(slot.startsAt).toLocaleTimeString([], {hour:'numeric',minute:'2-digit'}),endTime:slot.endsAt>slot.startsAt?new Date(slot.endsAt).toLocaleTimeString([], {hour:'numeric',minute:'2-digit'}):'',startsAt:slot.startsAt,name:slot.name,code:slot.code});}});}item.periodNumbers=mapped.filter(function(n,i){return mapped.indexOf(n)===i;}).sort(function(a,b){return a-b;});item.periodDetails=JSON.stringify(details);});return {state:'ready',rows:rows};});}).catch(function(e){return {state:'error',reason:reason(e)};});}"
            + "postJson('/api/Attendance/getDtaForStupage',body).catch(function(e){if(e&&e.message==='auth')throw e;return {output:{data:{subjectList:[]}},__attendanceUnavailable:true,__attendanceError:true};}).then(function(response){var data=response&&response.output&&response.output.data;var subjects=data&&data.subjectList,attendanceUnavailable=!!response.__attendanceUnavailable||!Array.isArray(subjects);"
            + "if(!Array.isArray(subjects))subjects=[];"
            + "var rows=subjects.map(function(s){return{code:s.SubjCd,name:s.SubjNm,attended:Number(s.pnt),total:Number(s.all)};})"
            + ".filter(function(r){return r.code&&r.name&&Number.isInteger(r.attended)&&Number.isInteger(r.total)&&r.attended>=0&&r.total>=r.attended;});"
            + "var profileProgression=p,login={},inst={};try{login=JSON.parse(localStorage.getItem('ngStorage-LoginDetails')||'{}');}catch(e){}try{inst=JSON.parse(localStorage.getItem('InId')||'{}');}catch(e){}"
            + "var roots=[p,login,login.Student,data];for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);if(/student|profile|user/i.test(k)){try{roots.push(JSON.parse(localStorage.getItem(k)));}catch(e){}}}"
            + "function find(keys){var found='';function walk(x,d){if(!x||typeof x!=='object'||d>5||found)return;Object.keys(x).some(function(k){var n=k.toLowerCase().replace(/[^a-z0-9]/g,'');var v=x[k];if(keys.indexOf(n)>=0&&(typeof v==='string'||typeof v==='number')&&String(v).trim()){found=String(v).trim();return true;}walk(v,d+1);return !!found;});}roots.forEach(function(x){walk(x,0);});return found;}"
            + "var fullName=[profileProgression.FNa,profileProgression.MNa,profileProgression.LNa].filter(function(x){return typeof x==='string'&&x.trim();}).join(' ').trim()||login.Name||find(['stuname','studentname','studentfullname','fullname']);"
            + "var roll=find(['rollno','rollnumber','sturollno','studentrollno','studentrollnumber','classrollno','regno','registrationno','registrationnumber','usn']);"
            + "var rollValue=roll||profileProgression.AdmNum||profileProgression.StuID||'';var rollLabel=roll?'Roll No.':(profileProgression.AdmNum?'Roll / Admission No.':(profileProgression.StuID?'Student ID':'Roll No.'));"
            + "var profile={name:fullName||'',institute:profileProgression.InName||inst.insNm||'',rollNo:rollValue,rollLabel:rollLabel};"
            + "var classLogPromise=Promise.resolve(window.__rollcallClassLogs||[]);if(includeHistory||!window.__rollcallClassLogs){var logBatches=[];for(var offset=0;offset<subjects.length;offset+=4){(function(part){logBatches.push(Promise.all(part.map(function(s){var meta={subjectId:String(s.SubjId),code:String(s.SubjCd||''),name:String(s.SubjNm||s.SubjCd||''),ok:false,rows:[]};return postJson('/api/getAttendanceByAttTypAndSubj',Object.assign({},body,{AttType:s.AttType,SubjId:s.SubjId})).then(function(r){var values=r&&r.output&&r.output.data;if(!Array.isArray(values))return meta;meta.ok=true;meta.rows=values.slice(0,1000).filter(function(r){var id=r.SubjId||r.SubID||r.SubId;var code=r.SubjCd||r.SubCd;return (id!=null&&String(id)===meta.subjectId)||(code!=null&&String(code).trim().toLowerCase()===meta.code.trim().toLowerCase());});if(values.length&&!meta.rows.length)meta.ok=false;return meta;}).catch(function(){return meta;});})));})(subjects.slice(offset,offset+4));}classLogPromise=Promise.all(logBatches).then(function(parts){return [].concat.apply([],parts);}).then(function(logs){window.__rollcallClassLogs=logs;return logs;});}"
            + "return Promise.all([timetablePromise,leavePromise,classLogPromise]).then(function(academic){var logs=Array.isArray(academic[2])?academic[2]:[],classes=academic[0]&&academic[0].rows||[],now=Date.now();function norm(v){return String(v||'').toLowerCase().replace(/[^a-z0-9]/g,'');}function markStatus(r){var v=r.present;if(v===true||String(v).toLowerCase()==='true'||String(v)==='1')return 'present';if(v===false||String(v).toLowerCase()==='false'||String(v)==='0')return 'absent';return 'unable_to_confirm';}function logTime(row){var d=String(row.ForDate||'').slice(0,10),t=String(row.FrTime||'').trim();if(!/^\\d{4}-\\d{2}-\\d{2}$/.test(d))return NaN;var parsed=Date.parse(d+'T'+t);if(!Number.isFinite(parsed))parsed=Date.parse(d+' '+t);return parsed;}var marks=[];classes.forEach(function(c){if(c.allDay||c.cancelled||c.endsAt<=0||c.endsAt>now||now-c.endsAt>43200000)return;var code=norm(c.code),batch=logs.find(function(x){var lc=norm(x.code);return x.ok&&code&&lc&&code===lc;});var matches=[];if(batch)matches=batch.rows.filter(function(r){var rt=logTime(r);return Number.isFinite(rt)&&Math.abs(rt-c.startsAt)<60000;});var status='unable_to_confirm';if(batch){var classDay=new Date(c.startsAt),expectedDay=classDay.getFullYear()+'-'+String(classDay.getMonth()+1).padStart(2,'0')+'-'+String(classDay.getDate()).padStart(2,'0');var sameDayLog=batch.rows.some(function(r){return String(r.ForDate||'').slice(0,10)===expectedDay;});if(!matches.length)status=sameDayLog?'unable_to_confirm':'not_taken';else{var states=matches.map(markStatus);status=states.every(function(x){return x==='present';})?'present':states.every(function(x){return x==='absent';})?'absent':'unable_to_confirm';}}marks.push({id:String(c.id||c.code)+'_'+c.startsAt,code:c.code,name:c.name,startsAt:c.startsAt,endsAt:c.endsAt,status:status});});var history=[];logs.forEach(function(batch){if(!batch.ok)return;batch.rows.forEach(function(r){var starts=logTime(r);if(!Number.isFinite(starts))return;history.push({id:batch.subjectId+'_'+String(r.ForDate||'')+'_'+String(r.FrTime||''),code:batch.code,name:batch.name,startsAt:starts,status:markStatus(r),leaveType:text(r.LvTy),leaveStatus:text(r.LeaveSt)});});});if(attendanceUnavailable&&academic[0].state!=='ready'){window.__rollcallAttendanceResult={state:'error',reason:'attendance and timetable unavailable'};return;}window.__rollcallAttendanceResult={state:'ready',rows:rows,attendanceUnavailable:attendanceUnavailable,attendanceError:!!response.__attendanceError,profile:profile,accountContext:body,semesterLabel:text(p.SemNm||p.SemName||p.Semester||p.SemNo||p.Sem),timetable:academic[0],leaves:academic[1],classAttendance:marks,history:history};});})"
            + ".catch(function(e){window.__rollcallAttendanceResult={state:e&&e.message==='auth'?'auth':'error',reason:reason(e)};});"
            + "return 'started';}catch(e){window.__rollcallAttendanceResult={state:'error'};return 'error';}})(__INCLUDE_ACADEMIC__,__INCLUDE_HISTORY__)";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayList<DashboardView.Announcement> rollcallAnnouncements = new ArrayList<>();
    private boolean announcementsLoading, announcementRequestInFlight;
    private boolean announcementPopupOpen;
    private final Runnable announcementPopupCheck = () -> showNewAnnouncementPopup(new ArrayList<>(rollcallAnnouncements));
    private String announcementsError = "";
    private final Runnable announcementRefresh = new Runnable() {
        @Override public void run() {
            refreshAnnouncements();
            handler.postDelayed(this, 60_000L);
        }
    };
    private TextView webStatus;
    private TextView kctPortalStatus;
    private View dashboard;
    private DashboardView dashboardView;
    private String dashboardMessage = "";
    private String syncErrorMessage = "";
    private String searchQuery = "";
    private LinearLayout webPage;
    private LinearLayout kctPortalPage;
    private FrameLayout onboardingPage;
    private FrameLayout myCamuConsentPage;
    private TextView myCamuConsentStatus;
    private Button myCamuConsentButton;
    private ScrollView aboutPage;
    private BellToggleView reminderBell;
    private TextView reminderPermissionHint;
    private TextView settingsTargetValue;
    private TextView onboardingChoiceStatus;
    private Button notificationSettingsButton;
    private WebView webView;
    private WebView kctWebView;
    private ScrollView profilePage;
    private ImageView profilePhotoView;
    private ImageView onboardingProfilePhotoView;
    private Button onboardingChoosePhotoButton;
    private Bitmap profilePhoto;
    private String lastAcademicImportSignature = "";
    private boolean kctLoginReturnPending;
    private long kctSyncStartedAt;
    private StartupAnimationView startupAnimation;
    private View startupDestination;
    private Animator startupRevealAnimator;
    private Button webSyncButton;
    private Button dashboardWebButton;
    private boolean syncInProgress;
    private boolean sessionCheckInProgress;
    private boolean initialSyncAttempted;
    private boolean sessionExpired;
    private boolean reconnectInProgress;
    private boolean reconnectAttempted;
    private boolean lastProgramAvailable;
    private int courseFilter;
    private boolean darkTheme;
    private int colorThemeIndex;
    private int customAccentColor;
    private int onboardingStep;
    private AppPalette palette;
    private boolean connectedOnce;
    private boolean forceForegroundSync;
    private boolean onboardingStarted;
    private boolean onboardingGoogleSignIn;
    private boolean onboardingNewGoogleAccount;
    private AlertDialog returningAccountDialog;
    private Button returningAccountContinue;
    private TextView returningAccountStatus;
    private boolean onboardingChoiceTransitioning;
    private Runnable onboardingAdvance;
    private String onboardingAttendanceStyle = "";
    private boolean classRemindersEnabled;
    private boolean hasClassAttendanceSync;
    private String latestClassAttendanceId = "", latestClassAttendanceStatus = "", latestClassAttendanceName = "";
    private double attendanceTarget = 75;
    private String studentName = "";
    private String displayName = "";
    private String instituteName = "";
    private String rollNumber = "";
    private String rollNumberLabel = "Roll No.";
    private final Set<String> expandedCourses = new HashSet<>();
    private int pollCount;
    private long lastAutoSyncAt;
    private long lastAcademicSyncAttemptAt;
    private long lastClassLogSyncAt;

    private final Runnable routeMonitor = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            String url = webView == null ? null : webView.getUrl();
            boolean portal = isCamuPortal(url);
            boolean pageReady = webView != null && webView.getProgress() >= 100;
            long nextCheck = connectedOnce ? AUTO_SYNC_INTERVAL_MS : SIGN_IN_CHECK_INTERVAL_MS;

            if (portal && pageReady && !syncInProgress && !sessionCheckInProgress)
                checkMyCamuSession();

            boolean webPageVisible = webPage != null && webPage.getVisibility() == View.VISIBLE;
            boolean webPageLoading = webView != null && webView.getProgress() < 100;
            if (!connectedOnce) nextCheck = SIGN_IN_CHECK_INTERVAL_MS;
            else if (webPageVisible || webPageLoading) nextCheck = WEB_PAGE_CHECK_INTERVAL_MS;
            else if (lastAutoSyncAt > 0) nextCheck = Math.max(1_000L,
                    Math.min(AUTO_SYNC_INTERVAL_MS, lastAutoSyncAt + AUTO_SYNC_INTERVAL_MS - now));
            handler.postDelayed(this, nextCheck);
        }
    };

    private final Runnable pollResult = new Runnable() {
        @Override public void run() {
            if (!syncInProgress) return;
            if (pollCount++ >= MAX_RESULT_POLLS) {
                finishSync("MyCamu did not return attendance in time. Tap Sync to try again.");
                return;
            }
            webView.evaluateJavascript("window.__rollcallAttendanceResult||{state:'pending'}", MainActivity.this::readResult);
        }
    };

    private final Runnable syncTimeout = () -> {
        if (syncInProgress) finishSync("MyCamu did not return attendance in time. Reopen MyCamu and try Sync again.");
    };

    private final Runnable scanKctAcademicPage = new Runnable() {
        @Override public void run() {
            if (kctWebView == null || kctPortalPage == null || kctPortalPage.getVisibility() != View.VISIBLE) return;
            Uri uri = Uri.parse(kctWebView.getUrl() == null ? "" : kctWebView.getUrl());
            if ("https".equalsIgnoreCase(uri.getScheme()) && "portal.kct.ac.in".equalsIgnoreCase(uri.getHost())) {
                kctWebView.evaluateJavascript(KCT_ACADEMIC_EXTRACTOR, MainActivity.this::readKctAcademicRecords);
                kctWebView.evaluateJavascript(KCT_INTERNAL_MARKS_EXTRACTOR, MainActivity.this::readKctInternalMarks);
                kctWebView.evaluateJavascript(KCT_EXAM_CARD_EXTRACTOR, MainActivity.this::readKctExamCards);
                if (BuildConfig.MYCAMU_ONLY)
                    kctWebView.evaluateJavascript(KCT_SESSION_STATE, MainActivity.this::onKctSessionStateChecked);
                else if (kctLoginReturnPending)
                    kctWebView.evaluateJavascript(KCT_AUTH_CHECK, MainActivity.this::onKctLoginChecked);
            }
            handler.postDelayed(this, 5000L);
        }
    };

    private static final String KCT_ACADEMIC_EXTRACTOR = "(function(){try{"
            + "if(location.protocol!=='https:'||location.hostname!=='portal.kct.ac.in')return {records:[]};"
            + "function clean(s){return String(s||'').replace(/\\u00a0/g,' ').replace(/[\\t ]+/g,' ').trim();}"
            + "function text(e){return clean(e&&e.innerText).slice(0,1200);}"
            + "var bodyText=clean(document.body&&document.body.innerText),lower=bodyText.toLowerCase();"
            + "var authenticated=!/(sign in|log in|verification code|enter code)/.test(lower)&&/(student profile|academics|exam scheduler|completed courses)/.test(lower);"
            + "if(!authenticated)return {authenticated:false,records:[],exams:[]};"
            + "function hasRecord(e){var s=text(e);return s.length<900&&/credit\\s*:/i.test(s)&&/grade\\s*:/i.test(s);}"
            + "var courseRoot=document.getElementById('Student_complete_course'),coursePane=courseRoot&&courseRoot.closest('.tab-pane'),courseVisible=!!courseRoot&&courseRoot.getClientRects().length>0&&getComputedStyle(courseRoot).display!=='none'&&(!coursePane||coursePane.classList.contains('active'));"
            + "var gcCards=courseVisible?Array.from(courseRoot.querySelectorAll('.gc-card')).filter(hasRecord):[],preferred=courseVisible?Array.from(courseRoot.querySelectorAll('.card,.course-card,.course-row,article,li,tr,[role=row]')).filter(hasRecord):[],cards=gcCards.length?gcCards:preferred.filter(function(e){return !preferred.some(function(c){return c!==e&&e.contains(c);});});if(courseVisible&&!cards.length){var generic=Array.from(courseRoot.querySelectorAll('div')).filter(hasRecord);cards=generic.filter(function(e){return !Array.from(e.children).some(hasRecord);});}var expectedCount=courseRoot?(String(courseRoot.textContent||'').match(/\\bgrade\\s*:/gi)||[]).length:0;"
            + "var semNodes=courseRoot?Array.from(courseRoot.querySelectorAll('*')).filter(function(e){var s=text(e);return s.length<180&&/\\bsemester\\s*[-:]?\\s*\\d{1,2}\\b/i.test(s);}).filter(function(e){return !Array.from(e.children).some(function(c){var s=text(c);return s.length<180&&/\\bsemester\\s*[-:]?\\s*\\d{1,2}\\b/i.test(s);});}):[];"
            + "var records=[];cards.forEach(function(card){var raw=text(card),lines=raw.split(/\\n+/).map(clean).filter(Boolean);"
            + "var cm=raw.match(/credit\\s*:\\s*(\\d+(?:\\.\\d+)?)/i),gm=raw.match(/grade\\s*:\\s*([A-Z][A-Z+]{0,2})/i),rm=raw.match(/result\\s*:\\s*([A-Z -]{2,24})/i);if(!cm||!gm)return;"
            + "var sem='';for(var i=0;i<semNodes.length;i++){if(semNodes[i].compareDocumentPosition(card)&Node.DOCUMENT_POSITION_FOLLOWING){var h=text(semNodes[i]),sm=h.match(/\\bsemester\\s*[-:]?\\s*(\\d{1,2})\\b/i),ym=h.match(/20\\d{2}(?:\\s*[-/]\\s*\\d{2,4})?/);if(sm)sem='Semester '+sm[1]+(ym?' · '+ym[0]:'');}}if(!sem)return;"
            + "var code='';for(var j=0;j<lines.length&&!code;j++){var tokens=lines[j].match(/[A-Z0-9][A-Z0-9/-]{3,21}/ig)||[];for(var q=0;q<tokens.length;q++)if(/[A-Z]/i.test(tokens[q])&&/\\d/.test(tokens[q])){code=tokens[q].toUpperCase();break;}}"
            + "var titleNode=card.querySelector('h1,h2,h3,h4,h5,[class*=course-name],[class*=subject-name],[class*=title]'),name=titleNode?text(titleNode):'';if(/faculty|staff|instructor|professor|^dr\\.?\\s/i.test(name))name='';"
            + "for(var k=0;!name&&k<lines.length;k++){var line=lines[k];if(/^(credit|grade|result|faculty|staff|instructor|handled by|course\\s*(code|id)|subject\\s*(code|id)|paper\\s*(code|id)|month\\s*&?\\s*year)\\s*:/i.test(line)||/\\b(faculty|instructor|professor)\\b/i.test(line)||/^dr\\.?\\s/i.test(line)||/semester\\s*[-:]?\\s*\\d+/i.test(line))continue;var candidate=code?line.replace(code,'').trim():line;if(candidate&&candidate.length>2&&candidate.length<120&&!/^20\\d{2}/.test(candidate)){name=candidate;break;}}"
            + "var grade=gm[1].toUpperCase();if(!/^(O|A\\+|A|B\\+|B|C|U|SA|WD|P|F|S)$/.test(grade))return;records.push({semester:sem,code:code,name:name||code,credits:Number(cm[1]),grade:grade,result:rm?clean(rm[1]).toUpperCase():''});});"
            + "function labelOf(e){return clean(e.getAttribute('aria-label')||e.getAttribute('title')||e.innerText);}var action='';"
            + "var stage=sessionStorage.getItem('rollcallKctStage')||'0',examPage=/exam/i.test(location.pathname)||Array.from(document.querySelectorAll('h1,h2,h3,[role=heading]')).some(function(e){return /exam scheduler|upcoming exam/i.test(text(e));});"
            + "var exams=[];if(examPage){function parseDate(ds,ts){var v=clean(ds),m=v.match(/^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$/),d;if(m)d=new Date(Number(m[1]),Number(m[2])-1,Number(m[3]));else{m=v.match(/^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$/);if(m)d=new Date(Number(m[3]),Number(m[2])-1,Number(m[1]));else{var parsed=Date.parse(v);if(!isFinite(parsed))return null;d=new Date(parsed);}}if(isNaN(d.getTime()))return null;var t=clean(ts).match(/\\b(\\d{1,2}):(\\d{2})\\s*(AM|PM)?\\b/i);if(!t)t=v.match(/\\b(\\d{1,2}):(\\d{2})\\s*(AM|PM)?\\b/i);var hasTime=!!t;if(t){var h=Number(t[1]);if(t[3]&&t[3].toUpperCase()==='PM'&&h<12)h+=12;if(t[3]&&t[3].toUpperCase()==='AM'&&h===12)h=0;d.setHours(h,Number(t[2]),0,0);}else d.setHours(0,0,0,0);return{at:d.getTime(),hasTime:hasTime};}Array.from(document.querySelectorAll('table')).forEach(function(table){var trs=Array.from(table.querySelectorAll('tr'));if(trs.length<2)return;var hi=trs.findIndex(function(r){var h=Array.from(r.querySelectorAll('th,td')).map(function(c){return text(c).toLowerCase();});return h.some(function(x){return /date/.test(x);})&&h.some(function(x){return /course|subject|paper|exam/.test(x);});});if(hi<0)return;var headers=Array.from(trs[hi].querySelectorAll('th,td')).map(function(c){return text(c).toLowerCase();});function cell(cells,re){var i=headers.findIndex(function(h){return re.test(h);});return i>=0&&cells[i]?text(cells[i]):'';}trs.slice(hi+1).forEach(function(r){var cells=Array.from(r.querySelectorAll('td,th'));if(!cells.length)return;var ds=cell(cells,/date/),course=cell(cells,/^(course|subject|paper)( name)?$/),type=cell(cells,/exam type|assessment|exam name|^exam$/),code=cell(cells,/course code|subject code|code/),venue=cell(cells,/venue|room|hall/),session=cell(cells,/session|an\\s*\\/\\s*fn/),status=cell(cells,/status/),time=cell(cells,/time/),date=parseDate(ds,time);if(!date||(!course&&!type&&!code))return;var title=(course||code||type).slice(0,120),sessionLabel=/\\b(a\\.?n\\.?|afternoon)\\b/i.test(session)?'AN':/\\b(f\\.?n\\.?|forenoon)\\b/i.test(session)?'FN':'',canonicalType=/embed/i.test(type)?'Embedded':/pract/i.test(type)?'Practical':/theor/i.test(type)?'Theory':type,details=[code,venue,status].filter(Boolean).join(' · ');exams.push({title:title,course:course,type:canonicalType,session:sessionLabel,code:code,details:details,startsAt:date.at,hasTime:date.hasTime});});});exams=exams.filter(function(e){return e.hasTime?e.startsAt>Date.now():new Date(e.startsAt).setHours(0,0,0,0)>=new Date().setHours(0,0,0,0);});exams.sort(function(a,b){return a.startsAt-b.startsAt;});}"
            + "if(courseVisible&&records.length>=2&&records.length===expectedCount&&stage!=='exam'){sessionStorage.setItem('rollcallKctStage','exam');sessionStorage.setItem('rollcallKctExamUrl',location.href);var examTab=Array.from(document.querySelectorAll('a,button,[role=tab],li,span,div')).find(function(e){return /^exam scheduler$/i.test(labelOf(e))&&e.getClientRects().length>0;});if(examTab)(examTab.closest('a,button,[role=tab],li')||examTab).click();}"
            + "else if(!records.length&&stage==='0'){var b=document.getElementById('academics-tab')||Array.from(document.querySelectorAll('a,button,[role=tab],li,span,div')).find(function(e){return /^academics$/i.test(labelOf(e));});if(b){(b.closest('a,button,[role=tab],li')||b).click();sessionStorage.setItem('rollcallKctStage','1');}}"
            + "else if(!records.length&&stage==='1'){var completed=document.getElementById('Course-tab');if(completed){completed.click();sessionStorage.setItem('rollcallKctStage','2');}}"
            + "var examRequested=sessionStorage.getItem('rollcallKctStage')==='exam',examVisited=examPage||(examRequested&&sessionStorage.getItem('rollcallKctExamUrl')!==location.href);"
            + "return {authenticated:true,records:records,complete:courseVisible&&records.length>=2&&records.length===expectedCount,expectedCount:expectedCount,candidateCount:cards.length,coursePanel:!courseRoot?'missing':courseVisible?'visible':'hidden',exams:exams,examPage:examVisited,stage:stage,action:action,source:courseVisible?'Student_complete_course':'none'};}catch(e){return {records:[]};}})()";
    private static final String KCT_EXAM_CARD_EXTRACTOR = "(function(){try{"
            + "var norm=function(s){return String(s||'').replace(/\\u00a0/g,' ').replace(/[\\t ]+/g,' ').trim();};"
            + "var body=norm(document.body&&document.body.innerText);if(!/exam scheduler/i.test(body))return {examPage:false,exams:[]};var verifiedEmpty=/no upcoming exams?|no exams? (are )?scheduled/i.test(body);"
            + "var leaves=Array.from(document.querySelectorAll('body *')).filter(function(e){return e.children.length===0&&/\\b(start in \\d+ days|today|tomorrow)\\b/i.test(norm(e.innerText));});"
            + "var seen={},exams=[];leaves.forEach(function(leaf){var node=leaf,chosen=null;for(var i=0;i<10&&node;i++,node=node.parentElement){var raw=norm(node.innerText);if(raw.length>600)break;var lines=String(node.innerText||'').split(/\\n+/).map(norm).filter(Boolean),codeLine=lines.find(function(line){return /\\b(?:\\d{2,4}[A-Z]{2,5}\\d{2,6}|[A-Z]{2,5}\\d{2,6})\\b/i.test(line)&&!/(roll|register|student|contact|email)/i.test(line);}),date=raw.match(/\\b(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})\\b/);if(codeLine&&date){chosen={raw:raw,lines:lines,codeLine:codeLine,date:date};break;}}if(!chosen)return;var raw=chosen.raw,lines=chosen.lines,codeMatch=chosen.codeLine.match(/\\b(?:\\d{2,4}[A-Z]{2,5}\\d{2,6}|[A-Z]{2,5}\\d{2,6})\\b/i),date=chosen.date,code=codeMatch[0].toUpperCase(),key=code+'|'+date[0];if(seen[key])return;seen[key]=1;var at=new Date(Number(date[3]),Number(date[2])-1,Number(date[1])).getTime();if(!Number.isFinite(at)||at<Date.now()-86400000)return;var course=chosen.codeLine.replace(codeMatch[0],'').replace(/^[\\s:–—-]+|[\\s:–—-]+$/g,'').trim()||code,typeLine=lines.find(function(line){return /\\b(embedded|theory|practical)\\b/i.test(line);})||'',type=/embed/i.test(typeLine)?'Embedded':/pract/i.test(typeLine)?'Practical':/theor/i.test(typeLine)?'Theory':'',sessionLine=lines.find(function(line){return /\\b(a\\.?n\\.?|f\\.?n\\.?|forenoon|afternoon)\\b/i.test(line);})||'',session=/\\b(a\\.?n\\.?|afternoon)\\b/i.test(sessionLine)?'AN':/\\b(f\\.?n\\.?|forenoon)\\b/i.test(sessionLine)?'FN':'',details=lines.filter(function(line){return line!==chosen.codeLine&&line!==typeLine&&line!==sessionLine&&!/\\b\\d{1,2}[-/]\\d{1,2}[-/]\\d{4}\\b/.test(line)&&!/^(upcoming|start in \\d+ days|today|tomorrow)$/i.test(line)&&!/^(roll number|register number|email|mobile|address)/i.test(line);}).slice(0,5).join(' · ');exams.push({title:course.slice(0,120),course:course,type:type,session:session,code:code,details:details.slice(0,180),startsAt:at,hasTime:false});});exams.sort(function(a,b){return a.startsAt-b.startsAt;});return {examPage:true,verified:exams.length>0||verifiedEmpty,exams:exams};}catch(_){return {examPage:false,exams:[]};}})()";
    private static final String KCT_AUTH_CHECK = "(function(){var t=(document.body&&document.body.innerText||'').toLowerCase();"
            + "return location.hostname==='portal.kct.ac.in'&&!/(sign in|log in|verification code|enter code)/.test(t)"
            + "&&(/student_profile/i.test(location.pathname)||/(student profile|student result|academics|completed courses)/.test(t));})()";
    private static final String KCT_SESSION_STATE = "(function(){try{if(location.protocol!=='https:'||location.hostname!=='portal.kct.ac.in')return 'unknown';"
            + "var body=(document.body&&document.body.innerText||'').toLowerCase(),path=location.pathname.toLowerCase();"
            + "var password=Array.from(document.querySelectorAll('input[type=password]')).some(function(e){return e.getClientRects().length>0;});"
            + "if(/student_profile|student_complete_course/.test(path)&&/(roll number|register number|programme|student profile)/.test(body))return 'authenticated';"
            + "var loginPath=path.indexOf('/login')>=0||path.indexOf('/signin')>=0||path.indexOf('/sign-in')>=0;"
            + "if(password||/session expired|session timeout|login required|sign in to continue|log in to continue/.test(body)||loginPath)return 'signed_out';"
            + "if(/student_profile|student_complete_course|academics|exam|internal.?mark/.test(path)||/(student profile|student result|academics|completed courses|exam scheduler)/.test(body))return 'authenticated';"
            + "return 'unknown';}catch(_){return 'unknown';}})()";

    private static final String KCT_INTERNAL_MARKS_EXTRACTOR = "(function(){try{"
            + "function clean(s){return String(s||'').replace(/\\u00a0/g,' ').replace(/[\\t ]+/g,' ').trim();}"
            + "var body=clean(document.body&&document.body.innerText),lower=body.toLowerCase();"
            + "var hasMarksLabel=/internal\\s+(assessment\\s+)?marks?/i.test(body),activeMarks=Array.from(document.querySelectorAll('h1,h2,h3,h4,[role=heading],[role=tab][aria-selected=true],.active')).some(function(e){return e.getClientRects().length>0&&/internal\\s+(assessment\\s+)?marks?/i.test(clean(e.innerText));});if(/(sign in|log in|verification code|enter code)/.test(lower)||!hasMarksLabel)return {marksPage:false,complete:false,records:[]};"
            + "function index(h,re){return h.findIndex(function(x){return re.test(x);});}"
            + "function nums(s){return clean(s).replace(/,/g,'').match(/-?\\d+(?:\\.\\d+)?/g)||[];}function num(s){var m=nums(s);return m.length?Number(m[0]):NaN;}"
            + "var semester='';Array.from(document.querySelectorAll('select')).some(function(sel){var label=clean([sel.id,sel.name,sel.getAttribute('aria-label'),sel.parentElement&&sel.parentElement.innerText].join(' '));if(!/semester|\\bsem\\b/i.test(label))return false;var opt=sel.options&&sel.options[sel.selectedIndex];semester=clean(opt&&opt.text);return /(?:semester|\\bsem\\b)\\s*[-:]?\\s*\\d+/i.test(semester);});"
            + "var records=[],invalid=0,matched=false;Array.from(document.querySelectorAll('table')).filter(function(t){return t.getClientRects().length>0&&getComputedStyle(t).display!=='none';}).forEach(function(table){var trs=Array.from(table.querySelectorAll('tr'));if(trs.length<2)return;var hi=-1,h=[],ci=-1,codei=-1,ai=-1,si=-1,mi=-1,se=-1,di=-1;trs.some(function(tr,i){var cells=Array.from(tr.querySelectorAll('th,td')),candidate=cells.map(function(c){return clean(c.innerText).toLowerCase();}),course=index(candidate,/^(course|subject|paper)( name)?$/),assessment=index(candidate,/assessment|test|component|\\bcia\\b|exam/),score=index(candidate,/(obtained|scored|secured|score)|^marks?$/),maximum=index(candidate,/(maximum|max marks?|out of|total marks?)/);if(course>=0&&assessment>=0&&score>=0&&maximum>=0){hi=i;h=candidate;ci=course;ai=assessment;si=score;mi=maximum;codei=index(h,/^(course|subject|paper) code$/);se=index(h,/^(semester|sem)$/);di=index(h,/^date$/);return true;}return false;});if(hi<0)return;"
            + "matched=true;var tableSem=semester;if(!tableSem){var node=table;for(var z=0;z<4&&node;z++,node=node.parentElement){var ctx=clean(node.innerText);if(ctx.length>900)break;var sm=ctx.match(/(?:semester|\\bsem\\b)\\s*[-:]?\\s*(\\d{1,2})(?:\\s*[·-]\\s*(20\\d{2}(?:\\s*[-/]\\s*\\d{2,4})?))?/i);if(sm){tableSem='Semester '+sm[1]+(sm[2]?' · '+sm[2]:'');break;}}}"
            + "trs.slice(hi+1).forEach(function(tr){var c=Array.from(tr.querySelectorAll('td,th'));if(c.length<=Math.max(ci,ai,si,mi,se,codei,di))return;var course=clean(c[ci].innerText),code=codei>=0?clean(c[codei].innerText):'',assessment=clean(c[ai].innerText),sem=se>=0?clean(c[se].innerText):tableSem,date=di>=0?clean(c[di].innerText):'';if(!course||!assessment||!sem)return;var scoreText=clean(c[si].innerText),maxText=clean(c[mi].innerText),score=num(scoreText),maximum=num(maxText);if(si===mi){var pair=nums(scoreText);if(pair.length>=2){score=Number(pair[0]);maximum=Number(pair[1]);}}var v=(scoreText+' '+maxText).toLowerCase(),status=/withheld/i.test(v)?'withheld':/absent|not published|pending|not available/i.test(v)?'missing':'published';if(status==='published'&&(!Number.isFinite(score)||!Number.isFinite(maximum)||maximum<=0||score<0||score>maximum)){invalid++;return;}var id=(code||course).toLowerCase()+'|'+sem.toLowerCase()+'|'+assessment.toLowerCase()+'|'+date.toLowerCase();records.push({id:id,courseCode:code,course:course,assessment:assessment,semester:sem,date:date,score:status==='published'?score:null,maximum:status==='published'?maximum:null,status:status,source:'KCT Internal Marks'});});});"
            + "var unique={};records.forEach(function(r){unique[r.id]=r;});records=Object.keys(unique).map(function(k){return unique[k];});return {marksPage:activeMarks||matched,tableMatched:matched,complete:matched&&records.length>0&&invalid===0,invalidRows:invalid,records:records};"
            + "}catch(_){return {marksPage:false,complete:false,records:[]};}})()";

    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        LiveSnapshotStore.initialize(this);
        ClassAttendanceNotifier.ensureChannels(this);
        android.content.SharedPreferences preferences = getPreferences(MODE_PRIVATE);
        if (preferences.getInt("class_matching_version", 0) < 2) {
            LiveSnapshotStore.classMarks(this, new ArrayList<>());
            preferences.edit().putInt("class_matching_version", 2)
                    .putLong("last_class_log_sync_attempt", 0).apply();
        }
        if (preferences.getInt("leave_period_schema_version", 0) < 1) {
            preferences.edit().putInt("leave_period_schema_version", 1)
                    .putLong("last_academic_sync_attempt", 0).apply();
        }
        if (preferences.getInt("kct_academic_schema_version", 0) < 2) {
            preferences.edit().remove(ACADEMIC_RECORDS_KEY).remove(ACADEMIC_UPDATED_KEY)
                    .remove(UPCOMING_EXAM_KEY).remove(UPCOMING_EXAMS_KEY).remove(EXAM_SCHEDULE_CHECKED_KEY)
                    .remove("last_academic_sync_attempt")
                    .putInt("kct_academic_schema_version", 2).apply();
        }
        if (preferences.getInt("kct_academic_schema_version", 0) < 4) {
            preferences.edit().remove(ACADEMIC_RECORDS_KEY).remove(ACADEMIC_UPDATED_KEY)
                    .remove(UPCOMING_EXAM_KEY).remove(UPCOMING_EXAMS_KEY).remove(EXAM_SCHEDULE_CHECKED_KEY)
                    .putInt("kct_academic_schema_version", 4).apply();
        }
        if (preferences.getInt("kct_academic_schema_version", 0) < 5) {
            preferences.edit().remove(ACADEMIC_RECORDS_KEY).remove(ACADEMIC_UPDATED_KEY)
                    .putInt("kct_academic_schema_version", 5).apply();
        }
        if (preferences.getInt("kct_academic_schema_version", 0) < 6) {
            preferences.edit().remove(ACADEMIC_RECORDS_KEY).remove(ACADEMIC_UPDATED_KEY)
                    .remove("kct_auto_import_attempted").putInt("kct_academic_schema_version", 6).apply();
        }
        if (preferences.getInt("kct_auto_import_flow_version", 0) < 10) {
            preferences.edit().remove("kct_auto_import_attempted")
                    .putInt("kct_auto_import_flow_version", 10).apply();
        }
        boolean resumeKctImport = preferences.getBoolean("kct_portal_authenticated", false)
                && "[]".equals(preferences.getString(ACADEMIC_RECORDS_KEY, "[]"))
                && !preferences.getBoolean("kct_auto_import_attempted", false);
        if (resumeKctImport) preferences.edit().putBoolean("kct_auto_import_attempted", true).apply();
        if (preferences.getInt("figma_ui_version", 0) > 0) {
            preferences.edit().remove("figma_ui_version").putBoolean(DARK_KEY, true)
                    .putInt(COLOR_THEME_KEY, AppPalette.VEYL).putInt(DARK_PALETTE_KEY, AppPalette.VEYL).apply();
        }
        if (preferences.getInt("rollback_design_version", 0) < 1) {
            preferences.edit().putInt("rollback_design_version", 1).putInt(COLOR_THEME_KEY,
                            preferences.getInt(COLOR_THEME_KEY, preferences.getInt(DARK_PALETTE_KEY, AppPalette.SIGNAL)))
                    .putInt(DARK_PALETTE_KEY, preferences.getInt(DARK_PALETTE_KEY, AppPalette.SIGNAL)).apply();
        }
        if (!preferences.getBoolean("torch_html_palette_applied", false)) {
            preferences.edit().putBoolean(DARK_KEY, true).putBoolean("torch_html_palette_applied", true).apply();
        }
        attendanceTarget = preferences.getInt("attendance_target", 75);
        darkTheme = true;
        colorThemeIndex = preferences.contains(COLOR_THEME_KEY) ? preferences.getInt(COLOR_THEME_KEY, AppPalette.SIGNAL)
                : preferences.getInt(DARK_PALETTE_KEY, AppPalette.SIGNAL);
        customAccentColor = preferences.getInt(CUSTOM_ACCENT_KEY, 0);
        if (AppPalette.normalizeIndex(colorThemeIndex) != colorThemeIndex) {
            colorThemeIndex = AppPalette.SIGNAL;
            preferences.edit().putInt(COLOR_THEME_KEY, colorThemeIndex).apply();
        }
        preferences.edit().putBoolean(DARK_KEY, true).putInt(COLOR_THEME_KEY, colorThemeIndex).apply();
        connectedOnce = preferences.getBoolean(CONNECTED_KEY, false) || !LiveSnapshotStore.get().attendance.isEmpty();
        onboardingStarted = false; // An unfinished connection always starts at the welcome screen.
        if (connectedOnce) preferences.edit().putBoolean(CONNECTED_KEY, true).apply();
        studentName = preferences.getString("student_name", "");
        displayName = cleanDisplayName(preferences.getString(DISPLAY_NAME_KEY, ""));
        instituteName = preferences.getString("institute_name", "");
        rollNumber = preferences.getString("roll_number", "");
        rollNumberLabel = preferences.getString("roll_number_label", "Roll No.");
        String savedProfilePhoto = preferences.getString("profile_photo_uri", "");
        if (!savedProfilePhoto.isEmpty()) {
            profilePhoto = decodeProfilePhoto(Uri.parse(savedProfilePhoto));
            if (profilePhoto == null) preferences.edit().remove("profile_photo_uri").apply();
        }
        lastAcademicSyncAttemptAt = preferences.getLong("last_academic_sync_attempt", 0);
        lastClassLogSyncAt = preferences.getLong("last_class_log_sync_attempt", 0);
        classRemindersEnabled = ClassReminderScheduler.enabled(this);
        ClassReminderScheduler.schedule(this, LiveSnapshotStore.get().timetable);
        if (!BuildConfig.MYCAMU_ONLY) UpdatePushNotifications.subscribeIfAllowed(this);
        ReleaseUpdateWorker.schedule(this);
        ReleaseUpdateNotifier.check(this);
        if (connectedOnce && preferences.getBoolean(MYCAMU_CONSENT_KEY, false)) scheduleBackgroundSync();
        else WorkManager.getInstance(getApplicationContext()).cancelUniqueWork("mycamu-attendance-sync");
        applyTheme();

        FrameLayout root = new FrameLayout(this);
        FrameLayout content = new FrameLayout(this);
        root.setBackgroundColor(CANVAS);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            content.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        dashboard = buildDashboardView();
        dashboard.setVisibility(connectedOnce ? View.VISIBLE : View.GONE);
        content.addView(dashboard, new FrameLayout.LayoutParams(-1, -1));
        webPage = buildWebPage();
        boolean showOnboarding = !connectedOnce && !onboardingStarted;
        webPage.setVisibility(connectedOnce || showOnboarding ? View.GONE : View.VISIBLE);
        content.addView(webPage, new FrameLayout.LayoutParams(-1, -1));
        onboardingPage = buildOnboardingPage();
        onboardingPage.setVisibility(showOnboarding ? View.VISIBLE : View.GONE);
        content.addView(onboardingPage, new FrameLayout.LayoutParams(-1, -1));
        aboutPage = buildAboutPage();
        aboutPage.setVisibility(View.GONE);
        content.addView(aboutPage, new FrameLayout.LayoutParams(-1, -1));
        profilePage = buildProfilePage();
        profilePage.setVisibility(View.GONE);
        content.addView(profilePage, new FrameLayout.LayoutParams(-1, -1));
        kctPortalPage = BuildConfig.MYCAMU_ONLY ? new LinearLayout(this) : buildKctPortalPage();
        kctPortalPage.setVisibility(View.GONE);
        content.addView(kctPortalPage, new FrameLayout.LayoutParams(-1, -1));
        myCamuConsentPage = buildMyCamuConsentPage();
        myCamuConsentPage.setVisibility(View.GONE);
        content.addView(myCamuConsentPage, new FrameLayout.LayoutParams(-1, -1));
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        setContentView(root);
        applyTheme();
        if (saved != null && saved.getBoolean("restore_profile_account", false)) showProfile();
        else if (saved != null && saved.getBoolean("restore_about_settings", false)) showAbout();
        else routeWidgetLaunch(getIntent());
        if (saved == null && palette.themeIndex != AppPalette.VEYL) showStartupAnimation(root);

        LiveSnapshotStore.setListener(this::render);
        webView.loadUrl(HOME);
        if (resumeKctImport) handler.postDelayed(this::showKctPortal, 3600L);
    }

    private void showStartupAnimation(FrameLayout root) {
        startupDestination = dashboard != null && dashboard.getVisibility() == View.VISIBLE ? dashboard
                : onboardingPage != null && onboardingPage.getVisibility() == View.VISIBLE ? onboardingPage
                : webPage != null && webPage.getVisibility() == View.VISIBLE ? webPage : aboutPage;
        if (startupDestination != null) startupDestination.setTranslationY(0f);
        startupAnimation = new StartupAnimationView(this, palette, new StartupAnimationView.TransitionListener() {
            @Override public void onStart() { beginStartupTransition(); }
            @Override public void onProgress(float progress) { updateStartupTransition(progress); }
        }, this::finishStartupAnimation);
        root.addView(startupAnimation, new FrameLayout.LayoutParams(-1, -1));
        root.requestApplyInsets();
        startupAnimation.start();
    }

    private void finishStartupAnimation() {
        if (startupAnimation == null) return;
        StartupAnimationView animation = startupAnimation;
        startupAnimation = null;
        animation.stop();
        if (startupDestination != null) startupDestination.setTranslationY(0f);
        if (startupRevealAnimator != null && startupRevealAnimator.isStarted()) startupRevealAnimator.end();
        startupRevealAnimator = null;
        startupDestination = null;
        ViewGroup parent = animation.getParent() instanceof ViewGroup ? (ViewGroup) animation.getParent() : null;
        if (parent != null) parent.removeView(animation);
        scheduleAnnouncementPopup();
    }

    private void beginStartupTransition() {
        if (startupDestination == null || startupDestination.getVisibility() != View.VISIBLE) {
            startupDestination = dashboard != null && dashboard.getVisibility() == View.VISIBLE ? dashboard
                    : onboardingPage != null && onboardingPage.getVisibility() == View.VISIBLE ? onboardingPage
                    : webPage != null && webPage.getVisibility() == View.VISIBLE ? webPage : aboutPage;
            if (startupDestination != null) startupDestination.setTranslationY(0f);
        }
        if (startupDestination == null || !startupDestination.isAttachedToWindow()
                || isFinishing() || isDestroyed()) return;
        int width = startupDestination.getWidth();
        int height = startupDestination.getHeight();
        if (width <= 0 || height <= 0) return;
        float centerX = width * .5f - startupDestination.getX();
        float centerY = height * .5f + dp(3f) - startupDestination.getY();
        float maxRadius = (float) Math.hypot(Math.max(centerX, width - centerX),
                Math.max(centerY, height - centerY));
        startupRevealAnimator = ViewAnimationUtils.createCircularReveal(startupDestination,
                Math.round(centerX), Math.round(centerY), 0f, maxRadius);
        startupRevealAnimator.setDuration(520L);
        startupRevealAnimator.setInterpolator(StartupAnimationView.TRANSITION_INTERPOLATOR);
        startupRevealAnimator.start();
    }

    private void updateStartupTransition(float progress) {
        if (progress >= 1f && startupRevealAnimator != null && startupRevealAnimator.isStarted())
            startupRevealAnimator.end();
    }

    private void applyTheme() {
        palette = AppPalette.get(true, colorThemeIndex, customAccentColor);
        themeTypography = ThemeTypography.load(this, palette.themeIndex);
        appTypeface = null;
        appBoldTypeface = null;
        INK = palette.ink; MUTED = palette.muted; CANVAS = palette.canvas;
        GREEN = palette.green; AMBER = palette.amber; RED = palette.red;
        SURFACE = palette.surface; BORDER = palette.border; SECONDARY = palette.soft;
        TRACK = palette.track; BUTTON = palette.button; BUTTON_TEXT = palette.buttonText;
        HIGHLIGHT = palette.highlight; HERO = palette.hero; HERO_TEXT = palette.heroText; HERO_MUTED = palette.heroMuted;
        int systemBarColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? Color.TRANSPARENT : CANVAS;
        getWindow().setStatusBarColor(systemBarColor);
        getWindow().setNavigationBarColor(systemBarColor);
        getWindow().getDecorView().setBackgroundColor(CANVAS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
        }
        int lightBars = 0;
        int barMask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) controller.setSystemBarsAppearance(lightBars, barMask);
        } else {
            int systemUi = 0;
            View decor = getWindow().getDecorView();
            int layoutFlags = decor.getSystemUiVisibility()
                    & (View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            decor.setSystemUiVisibility(systemUi | layoutFlags);
        }
    }

    private DashboardView buildDashboardView() {
        dashboardView = new DashboardView(this, new DashboardView.Actions() {
            @Override public void onSync() { syncAttendance(true); }
            @Override public void onPortal() { showMyCamu(); }
            @Override public void onAcademicsPortal() { showKctPortal(); }
            @Override public void onTarget() { chooseTarget(); }
            @Override public void onAbout() { showAbout(); }
            @Override public void onProfile() { showProfile(); }
            @Override public void onCheckUpdates() {
                ReleaseUpdateNotifier.checkNow(MainActivity.this, (release, error) -> {
                    if (release != null) ReleaseUpdateNotifier.openUpdate(MainActivity.this, release);
                    else Toast.makeText(MainActivity.this, error.isEmpty() ? "You’re up to date." : error, Toast.LENGTH_SHORT).show();
                });
            }
            @Override public void onRemindersToggle() {
                if (classRemindersEnabled) confirmDisableReminders();
                else setClassRemindersEnabled(true);
            }
            @Override public void onFilter(int filter) { courseFilter = filter; }
            @Override public void onQuery(String value) { searchQuery = value; }
            @Override public void onCourse(String code) {
                if (!expandedCourses.add(code)) expandedCourses.remove(code);
                render(LiveSnapshotStore.get());
            }
            @Override public void onSemester(String key) {
                if (SemesterSnapshotStore.snapshot(MainActivity.this, key) == null) return;
                selectedSemesterKey = key;
                render(LiveSnapshotStore.get());
            }
            @Override public void onAnnouncementReceipt(String campaignId, String receiptState) {
                saveAnnouncementReceipt(campaignId, receiptState);
            }
            @Override public void onHomePageShown() {
                onLivePageShown();
                scheduleAnnouncementPopup();
            }
            @Override public void onLivePageShown() {
                if (selectedSemesterKey.isEmpty()) return;
                selectedSemesterKey = "";
                render(LiveSnapshotStore.get());
            }
        }, palette);
        dashboardView.setProfilePhoto(profilePhoto);
        render(LiveSnapshotStore.get());
        return dashboardView;
    }

    private Bitmap decodeProfilePhoto(Uri uri) {
        if (uri == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                if (input == null) return null;
                BitmapFactory.decodeStream(input, null, bounds);
            }
            int sample = 1;
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                return input == null ? null : BitmapFactory.decodeStream(input, null, options);
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private void openProfilePhotoPicker() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.setType("image/*");
        picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(picker, PROFILE_PHOTO_REQUEST);
    }

    private void setProfilePhoto(Uri uri) {
        Bitmap selected = decodeProfilePhoto(uri);
        if (selected == null) {
            Toast.makeText(this, "That image couldn’t be opened. Choose another photo.", Toast.LENGTH_LONG).show();
            return;
        }
        profilePhoto = selected;
        getPreferences(MODE_PRIVATE).edit().putString("profile_photo_uri", uri.toString()).apply();
        updateProfilePhotoViews();
        Toast.makeText(this, "Profile photo updated", Toast.LENGTH_SHORT).show();
    }

    private void updateProfilePhotoViews() {
        if (profilePhotoView != null) {
            profilePhotoView.setImageBitmap(profilePhoto);
            profilePhotoView.setVisibility(profilePhoto == null ? View.GONE : View.VISIBLE);
        }
        if (onboardingProfilePhotoView != null) {
            onboardingProfilePhotoView.setImageBitmap(profilePhoto);
            onboardingProfilePhotoView.setVisibility(profilePhoto == null ? View.GONE : View.VISIBLE);
        }
        if (onboardingChoosePhotoButton != null)
            onboardingChoosePhotoButton.setText(profilePhoto == null ? "Choose profile photo" : "Change photo");
        if (dashboardView != null) dashboardView.setProfilePhoto(profilePhoto);
    }

    private EditText newDisplayNameField(String value, String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setText(value);
        field.setHint(hint);
        field.setTextSize(15);
        field.setTextColor(INK);
        field.setHintTextColor(MUTED);
        field.setTypeface(appTypeface());
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
                | android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        field.setPadding(dp(14), 0, dp(14), 0);
        field.setBackground(background(SURFACE, BORDER, palette.controlRadius));
        return field;
    }

    private String cleanDisplayName(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private boolean saveDisplayName(String value) {
        String cleaned = cleanDisplayName(value);
        if (cleaned.isEmpty()) return false;
        displayName = cleaned;
        getPreferences(MODE_PRIVATE).edit().putString(DISPLAY_NAME_KEY, displayName).apply();
        render(LiveSnapshotStore.get());
        return true;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PROFILE_PHOTO_REQUEST || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            setProfilePhoto(uri);
        } catch (SecurityException error) {
            Toast.makeText(this, "Rollcall couldn’t access that photo. Please choose it again.", Toast.LENGTH_LONG).show();
        }
    }

    private FrameLayout buildOnboardingPage() {
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(CANVAS);
        page.addView(buildOnboardingStep(0), new FrameLayout.LayoutParams(-1, -1));
        return page;
    }

    private void showOnboardingStep(int step) {
        if (onboardingPage == null) return;
        onboardingStep = step;
        if (onboardingAdvance != null) handler.removeCallbacks(onboardingAdvance);
        onboardingAdvance = null;
        onboardingChoiceTransitioning = false;
        onboardingChoiceStatus = null;
        View previous = onboardingPage.getChildCount() == 0 ? null : onboardingPage.getChildAt(onboardingPage.getChildCount() - 1);
        View next = buildOnboardingStep(step);
        onboardingPage.addView(next, new FrameLayout.LayoutParams(-1, -1));
        if (!animationsEnabled() || previous == null) {
            onboardingPage.removeAllViews();
            onboardingPage.addView(next, new FrameLayout.LayoutParams(-1, -1));
            return;
        }
        next.setTranslationY(dp(12));
        next.animate().translationY(0f).setDuration(220)
                .setInterpolator(new android.view.animation.PathInterpolator(.2f, 0f, 0f, 1f)).start();
        previous.animate().alpha(.9f).translationY(-dp(4)).setDuration(140)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).withEndAction(() -> {
                    if (previous.getParent() == onboardingPage) onboardingPage.removeView(previous);
                }).start();
    }

    private boolean animationsEnabled() {
        return Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled();
    }

    private void showAppScreen(View incoming) {
        if (incoming == null) return;
        View[] screens = {onboardingPage, webPage, dashboard, aboutPage, profilePage, kctPortalPage, myCamuConsentPage};
        boolean entering = incoming.getVisibility() != View.VISIBLE;
        for (View screen : screens) {
            if (screen == null) continue;
            screen.animate().cancel();
            screen.setAlpha(1f);
            screen.setTranslationY(0f);
            screen.setVisibility(screen == incoming ? View.VISIBLE : View.GONE);
        }
        incoming.bringToFront();
        if (incoming == dashboard) scheduleAnnouncementPopup();
        if (!entering || startupAnimation != null || !animationsEnabled()) return;
        if (incoming == dashboard && dashboardView != null) {
            dashboardView.animateCurrentPageEntry();
            return;
        }
        incoming.setTranslationY(dp(10));
        incoming.animate().translationY(0f).setDuration(200)
                .setInterpolator(new android.view.animation.PathInterpolator(.2f, 0f, 0f, 1f)).start();
    }

    private View buildOnboardingStep(int step) {
        final int paper = palette.canvas, ink = palette.ink, muted = palette.muted;
        ScrollView scroll = new ScrollView(this);
        NativeMotion.enableScrollDissolve(scroll, dp(24));
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(paper);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(28), dp(24), dp(28), dp(28));
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(android.view.Gravity.CENTER_VERTICAL);
        RollcallLogo brandMark = new RollcallLogo(this, palette);
        brandMark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (palette.themeIndex != AppPalette.VEYL)
            brand.addView(brandMark, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView brandName = text("rollcall.", 23, ink, Typeface.BOLD);
        android.text.SpannableString wordmark = new android.text.SpannableString("rollcall.");
        wordmark.setSpan(new android.text.style.ForegroundColorSpan(palette.highlight),
                8, 9, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        brandName.setText(palette.themeIndex == AppPalette.VEYL ? "Rollcall" : wordmark);
        LinearLayout.LayoutParams brandNameParams = new LinearLayout.LayoutParams(-2, -2);
        brandNameParams.leftMargin = palette.themeIndex == AppPalette.VEYL ? 0 : dp(10);
        brand.addView(brandName, brandNameParams);
        content.addView(brand);
        if (step > 0) {
            TextView back = text("‹  Back", 13, muted, Typeface.BOLD);
            back.setPadding(0, dp(18), 0, dp(8));
            back.setOnClickListener(v -> showOnboardingStep(step - 1));
            content.addView(back);
        } else {
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(34)));
        }

        TextView progress = text("GET STARTED  ·  0" + (step + 1) + " / 06", 10, muted, Typeface.BOLD);
        progress.setLetterSpacing(palette.themeIndex == AppPalette.VEYL ? 0f : .12f);
        if (palette.themeIndex == AppPalette.VEYL) progress.setText("Step " + (step + 1) + " of 6");
        content.addView(progress);

        if (step == 0) {
            content.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            LinearLayout signal = new LinearLayout(this);
            signal.setOrientation(LinearLayout.VERTICAL);
            signal.setPadding(dp(22), dp(20), dp(22), dp(20));
            signal.setBackground(background(HERO, 0, 18));
            signal.addView(text(palette.themeIndex == AppPalette.VEYL ? "Welcome to Rollcall" : "ROLLCALL / ACADEMIC TRANSMISSION 001",
                    10, HERO_TEXT, Typeface.BOLD));
            TextView headline = text(palette.themeIndex == AppPalette.VEYL ? "Your attendance,\nin one place." : "A LITTLE\nCLARITY.\nA BETTER\nWEEK.", 39,
                    HERO_TEXT, Typeface.BOLD);
            headline.setLetterSpacing(palette.themeIndex == AppPalette.VEYL ? -.02f : -.075f);
            headline.setLineSpacing(0f, .97f);
            signal.addView(headline, topMargin(-1, -2, 28));
            TextView intro = text("Your attendance, classes and next steps. Together, in a place that feels like yours.",
                    12, HERO_TEXT, Typeface.NORMAL);
            intro.setLineSpacing(dp(3), 1f);
            signal.addView(intro, topMargin(-1, -2, 18));
            signal.addView(text(palette.themeIndex == AppPalette.VEYL ? "MyCamu attendance and timetable" : "↗  ONE CLASS AT A TIME", 10, HERO_TEXT, Typeface.BOLD),
                    topMargin(-1, -2, 20));
            content.addView(signal, topMargin(-1, -2, 18));
            content.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            TextView label = text("MADE FOR YOUR ACTUAL CLASS WEEK", 10, muted, Typeface.BOLD);
            label.setLetterSpacing(.1f);
            label.setGravity(android.view.Gravity.CENTER);
            label.setPadding(0, dp(22), 0, dp(12));
            content.addView(label);
            content.addView(onboardingButton(BuildConfig.MYCAMU_ONLY ? "Continue with MyCamu  ↗" : "Continue with Google  ↗",
                    palette.button, palette.buttonText, v -> {
                        if (BuildConfig.MYCAMU_ONLY) showOnboardingStep(1);
                        else {
                            onboardingGoogleSignIn = true;
                            startGoogleSignIn();
                        }
                    }), new LinearLayout.LayoutParams(-1, dp(56)));
        } else if (step == 1) {
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(42)));
            TextView headline = text("Class reminders.", 35, ink, Typeface.BOLD);
            headline.setTypeface(themeTypography.display, Typeface.BOLD);
            content.addView(headline);
            content.addView(onboardingArtifact(1), topMargin(-1, dp(126), 12));
            boolean allowed = Build.VERSION.SDK_INT < 33 || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
            TextView detail = text(BuildConfig.MYCAMU_ONLY
                            ? "Rollcall uses your saved timetable for class reminders and alerts you when a GitHub app update is available."
                            : allowed
                            ? "Rollcall can send class reminders, attendance changes, OD decisions, and schedule updates. Class reminders arrive about 10 minutes before class."
                            : "Allow notifications for class reminders, attendance changes, OD decisions, and schedule updates. Class reminders arrive about 10 minutes before class.",
                    15, muted, Typeface.NORMAL);
            detail.setLineSpacing(dp(4), 1f);
            detail.setPadding(0, dp(14), 0, dp(18));
            content.addView(detail);
            LinearLayout howItWorks = onboardingCard();
            howItWorks.setBackground(background(palette.focusSurface, palette.focusBorder, 16));
            howItWorks.addView(text("HOW IT WORKS", 10, INK, Typeface.BOLD));
            TextView note = text(BuildConfig.MYCAMU_ONLY
                    ? "Rollcall checks GitHub for updates while open and in the background. You can update in place or ask for a reminder in 24 hours. Android controls notification delivery."
                    : "Rollcall checks for updates while open and refreshes in the background when Android allows. Class reminders use your saved timetable; event alerts follow Android notification settings.",
                    13, MUTED, Typeface.NORMAL);
            note.setLineSpacing(dp(3), 1f);
            note.setPadding(0, dp(8), 0, 0);
            howItWorks.addView(note);
            content.addView(howItWorks);
            content.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            boolean openNotificationSettings = !allowed
                    && getPreferences(MODE_PRIVATE).getBoolean(NOTIFICATION_PERMISSION_DENIED_KEY, false)
                    && !shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS);
            String permissionAction = allowed ? "Continue  →"
                    : openNotificationSettings ? "Open notification settings  →" : "Allow notifications  →";
            content.addView(onboardingButton(permissionAction, palette.button, palette.buttonText,
                    v -> requestOnboardingNotifications()), new LinearLayout.LayoutParams(-1, dp(56)));
            TextView skip = text("Not now", 14, muted, Typeface.BOLD);
            skip.setGravity(android.view.Gravity.CENTER);
            skip.setMinHeight(dp(48));
            skip.setOnClickListener(v -> showOnboardingStep(2));
            content.addView(skip);
        } else if (step == 2) {
            onboardingChoiceTransitioning = false;
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(22)));
            TextView headline = text("What should\nwe focus on?", 35, ink, Typeface.BOLD);
            headline.setTypeface(themeTypography.display, Typeface.BOLD);
            content.addView(headline);
            addOnboardingChoiceGroup(content, "What do you want help with first?",
                    new String[]{"Keep attendance on track", "Find safe skips", "See my week at a glance"},
                    new int[]{R.drawable.ic_onboarding_target, R.drawable.ic_nav_courses, R.drawable.ic_nav_week});
        } else if (step == 3) {
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(26)));
            TextView headline = text("Make it yours.", 35, ink, Typeface.BOLD);
            headline.setTypeface(themeTypography.display, Typeface.BOLD);
            content.addView(headline);
            TextView intro = text("Choose a display name and photo for your Rollcall home screen. You can change either later in Profile.",
                    14, muted, Typeface.NORMAL);
            intro.setLineSpacing(dp(3), 1f);
            content.addView(intro, topMargin(-1, -2, 8));

            FrameLayout avatar = new FrameLayout(this);
            GradientDrawable avatarBackground = new GradientDrawable();
            avatarBackground.setShape(GradientDrawable.OVAL);
            avatarBackground.setColor(palette.focusSurface);
            avatarBackground.setStroke(dp(1), palette.focusBorder);
            avatar.setBackground(avatarBackground);
            TextView initials = text("R", 26, palette.muted, Typeface.BOLD);
            initials.setGravity(android.view.Gravity.CENTER);
            avatar.addView(initials, new FrameLayout.LayoutParams(-1, -1));
            onboardingProfilePhotoView = new ImageView(this);
            onboardingProfilePhotoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            onboardingProfilePhotoView.setBackground(avatarBackground);
            onboardingProfilePhotoView.setClipToOutline(true);
            onboardingProfilePhotoView.setContentDescription("Selected profile photo preview");
            onboardingProfilePhotoView.setImageBitmap(profilePhoto);
            onboardingProfilePhotoView.setVisibility(profilePhoto == null ? View.GONE : View.VISIBLE);
            avatar.addView(onboardingProfilePhotoView, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout photoRow = new LinearLayout(this);
            photoRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            photoRow.addView(avatar, new LinearLayout.LayoutParams(dp(76), dp(76)));
            onboardingChoosePhotoButton = button(profilePhoto == null ? "Choose profile photo" : "Change photo");
            onboardingChoosePhotoButton.setOnClickListener(v -> openProfilePhotoPicker());
            LinearLayout.LayoutParams choosePhotoParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
            choosePhotoParams.leftMargin = dp(14);
            photoRow.addView(onboardingChoosePhotoButton, choosePhotoParams);
            content.addView(photoRow, topMargin(-1, -2, 22));
            content.addView(text("DISPLAY NAME", 11, muted, Typeface.BOLD), topMargin(-1, -2, 22));
            EditText nameField = newDisplayNameField(displayName, "What should we call you?");
            content.addView(nameField, topMargin(-1, dp(54), 6));
            content.addView(text("Your photo stays on this device. Your display name is used only in Rollcall.",
                    12, muted, Typeface.NORMAL), topMargin(-1, -2, 8));
            content.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            content.addView(onboardingButton("Save profile & continue", palette.button, palette.buttonText, v -> {
                if (!saveDisplayName(nameField.getText().toString())) {
                    nameField.setError("Enter a display name to continue");
                    nameField.requestFocus();
                    return;
                }
                getPreferences(MODE_PRIVATE).edit().putBoolean(PROFILE_SETUP_COMPLETED_KEY, true).apply();
                onboardingProfilePhotoView = null;
                onboardingChoosePhotoButton = null;
                showOnboardingStep(4);
            }), new LinearLayout.LayoutParams(-1, dp(54)));
            TextView skip = text("Skip for now", 14, muted, Typeface.BOLD);
            skip.setGravity(android.view.Gravity.CENTER);
            skip.setMinHeight(dp(48));
            skip.setOnClickListener(v -> {
                getPreferences(MODE_PRIVATE).edit().putBoolean(PROFILE_SETUP_COMPLETED_KEY, true).apply();
                onboardingProfilePhotoView = null;
                onboardingChoosePhotoButton = null;
                showOnboardingStep(4);
            });
            content.addView(skip);
        } else if (step == 4) {
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(24)));
            TextView headline = text("Choose your look.", 34, ink, Typeface.BOLD);
            headline.setTypeface(themeTypography.display, Typeface.BOLD);
            content.addView(headline);
            TextView intro = text("Pick a Rollcall style, then tune its accent to a color that feels like yours.",
                    14, muted, Typeface.NORMAL);
            intro.setLineSpacing(dp(3), 1f);
            content.addView(intro, topMargin(-1, -2, 14));
            content.addView(buildThemeGallery());
            TextView colorHeading = text("MAKE THE ACCENT YOURS", 10, palette.highlight, Typeface.BOLD);
            colorHeading.setLetterSpacing(.1f);
            content.addView(colorHeading, topMargin(-1, -2, 18));
            content.addView(buildAccentPickerRow());
            TextView note = text("Rollcall adjusts its surfaces and text contrast around your chosen color.",
                    12, muted, Typeface.NORMAL);
            note.setLineSpacing(dp(3), 1f);
            content.addView(note, topMargin(-1, -2, 8));
            content.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            content.addView(onboardingButton("Continue  →", palette.button, palette.buttonText,
                    v -> showOnboardingStep(5)), new LinearLayout.LayoutParams(-1, dp(56)));
        } else {
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(28)));
            TextView headline = text("Your week.\nAll in one place.", 35, ink, Typeface.BOLD);
            headline.setTypeface(themeTypography.display, Typeface.BOLD);
            content.addView(headline);
            content.addView(onboardingArtifact(2), topMargin(-1, dp(112), 12));
            TextView accountIntro = text(BuildConfig.MYCAMU_ONLY
                    ? "Connect MyCamu to build your attendance dashboard. Your academic data and preferences stay on this phone."
                    : "Connect MyCamu to build your attendance dashboard. Your Rollcall web account is optional and lives in Profile.", 14, muted, Typeface.NORMAL);
            accountIntro.setLineSpacing(dp(4), 1f);
            content.addView(accountIntro, topMargin(-1, -2, 12));
            content.addView(new View(this), new LinearLayout.LayoutParams(1, dp(28)));
            content.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
            content.addView(onboardingButton("Connect MyCamu  →", palette.button, palette.buttonText,
                    v -> startMyCamuConnection()), new LinearLayout.LayoutParams(-1, dp(56)));
            TextView note = text("MyCamu provides your classes. Rollcall never asks for your MyCamu password.",
                    12, muted, Typeface.NORMAL);
            note.setGravity(android.view.Gravity.CENTER);
            note.setLineSpacing(dp(3), 1f);
            note.setPadding(0, dp(12), 0, 0);
            content.addView(note);
        }
        if (step != 5) return scroll;
        SignalShapeGridView grid = new SignalShapeGridView(this, palette);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(paper);
        if (palette.themeIndex != AppPalette.VEYL) frame.addView(grid, new FrameLayout.LayoutParams(-1, -1));
        scroll.setBackgroundColor(Color.TRANSPARENT);
        scroll.setOnTouchListener((v, event) -> { grid.setPointer(event.getX(), event.getY()); return false; });
        frame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        return frame;
    }

    private Button onboardingButton(String label, int fill, int textColor, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(palette.themeIndex == AppPalette.VEYL ? label.replace("  ↗", "") : label);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTypeface(boldAppTypeface());
        button.setTextColor(textColor);
        button.setBackground(background(fill, 0, 8));
        button.setOnClickListener(action);
        button.setOnTouchListener((view, event) -> {
            if (Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled()) return false;
            int type = event.getActionMasked();
            if (type == android.view.MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                view.animate().scaleX(.975f).scaleY(.975f).setDuration(85).start();
            } else if (type == android.view.MotionEvent.ACTION_UP
                    || type == android.view.MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(155)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(1.7f)).start();
            }
            return false;
        });
        return button;
    }

    private View onboardingArtifact(int kind) {
        FrameLayout art = new FrameLayout(this);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        View backing = new View(this);
        backing.setBackground(background(palette.focusSurface, palette.ink, 12));
        backing.setRotation(5f);
        FrameLayout.LayoutParams back = new FrameLayout.LayoutParams(dp(190), dp(94), android.view.Gravity.CENTER);
        back.leftMargin = dp(12);
        art.addView(backing, back);
        LinearLayout face = new LinearLayout(this);
        face.setGravity(android.view.Gravity.CENTER_VERTICAL);
        face.setPadding(dp(16), dp(12), dp(16), dp(12));
        face.setBackground(background(palette.surface, palette.ink, 12));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        String kicker = kind == 0 ? "THE WEEK / LIVE" : kind == 1 ? "CLASS ALERT" : "ROLLCALL ACCOUNT";
        String value = kind == 0 ? new SimpleDateFormat("EEE · d MMM", Locale.getDefault()).format(new Date()).toUpperCase(Locale.getDefault())
                : kind == 1 ? "10 MIN BEFORE" : "YOUR DATA, IN SYNC";
        copy.addView(text(kicker, 9, palette.highlight, Typeface.BOLD));
        TextView detail = text(value, 14, palette.ink, Typeface.BOLD);
        detail.setMaxLines(2);
        copy.addView(detail, topMargin(-1, -2, 6));
        face.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        if (kind == 1) {
            ImageView icon = new ImageView(this);
            icon.setImageResource(R.drawable.ic_notification_bell);
            icon.setColorFilter(palette.ink);
            face.addView(icon, new LinearLayout.LayoutParams(dp(30), dp(30)));
        } else if (kind == 2) {
            RollcallLogo mark = new RollcallLogo(this, palette);
            face.addView(mark, new LinearLayout.LayoutParams(dp(36), dp(36)));
        } else {
            TextView marker = text(new SimpleDateFormat("ww", Locale.getDefault()).format(new Date()), 34, palette.ink, Typeface.BOLD);
            marker.setIncludeFontPadding(false);
            face.addView(marker);
        }
        FrameLayout.LayoutParams front = new FrameLayout.LayoutParams(dp(216), dp(86), android.view.Gravity.CENTER);
        front.rightMargin = dp(12);
        face.setRotation(-2f);
        art.addView(face, front);
        return art;
    }

    private LinearLayout onboardingCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(background(palette.surface, palette.border, 16));
        return card;
    }

    private void addOnboardingChoiceGroup(LinearLayout parent, String question, String[] choices, int[] icons) {
        final int ink = palette.ink, paper = palette.heroText;
        TextView heading = text(question, 14, ink, Typeface.BOLD);
        heading.setPadding(0, dp(6), 0, dp(8));
        parent.addView(heading);
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setClipChildren(false);
        group.setClipToPadding(false);
        parent.setClipChildren(false);
        parent.setClipToPadding(false);
        String selected = onboardingAttendanceStyle;
        TextView[] labels = new TextView[choices.length];
        ImageView[] marks = new ImageView[choices.length];
        TextView[] checks = new TextView[choices.length];
        for (int i = 0; i < choices.length; i++) {
            final int optionIndex = i;
            final String choice = choices[i];
            final int icon = icons[i];
            boolean chosen = choice.equals(selected);
            LinearLayout option = new LinearLayout(this);
            option.setGravity(android.view.Gravity.CENTER_VERTICAL);
            option.setPadding(dp(14), 0, dp(14), 0);
            option.setBackground(background(chosen ? palette.hero : palette.focusSurface,
                    chosen ? palette.hero : palette.focusBorder, 12));
            ImageView mark = new ImageView(this);
            mark.setImageResource(icon);
            mark.setColorFilter(chosen ? paper : ink);
            option.addView(mark, new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView label = text(choice, 14, chosen ? paper : ink, Typeface.BOLD);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1f);
            labelParams.leftMargin = dp(12);
            option.addView(label, labelParams);
            TextView check = text("✓", 17, paper, Typeface.BOLD);
            check.setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
            option.addView(check);
            labels[i] = label;
            marks[i] = mark;
            checks[i] = check;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(50));
            params.bottomMargin = dp(6);
            group.addView(option, params);
            option.setOnClickListener(v -> {
                if (onboardingChoiceTransitioning) return;
                onboardingAttendanceStyle = choice;
                onboardingChoiceTransitioning = true;
                for (int itemIndex = 0; itemIndex < group.getChildCount(); itemIndex++) {
                    boolean isChosen = choices[itemIndex].equals(choice);
                    View item = group.getChildAt(itemIndex);
                    item.setBackground(background(isChosen ? palette.hero : palette.focusSurface,
                            isChosen ? palette.hero : palette.focusBorder, 12));
                    labels[itemIndex].setTextColor(isChosen ? paper : ink);
                    marks[itemIndex].setColorFilter(isChosen ? paper : ink);
                    checks[itemIndex].setVisibility(isChosen ? View.VISIBLE : View.INVISIBLE);
                    item.setEnabled(false);
                }
                View chosenView = v;
                chosenView.animate().scaleX(1.035f).scaleY(1.035f).setDuration(110)
                        .withEndAction(() -> chosenView.animate().scaleX(1f).scaleY(1f).setDuration(150).start()).start();
                checks[optionIndex].setScaleX(.4f);
                checks[optionIndex].setScaleY(.4f);
                checks[optionIndex].animate().scaleX(1f).scaleY(1f).setDuration(220).start();
                onboardingChoiceStatus.setText("Great choice. Let’s set up your profile.");
                onboardingChoiceStatus.setVisibility(View.VISIBLE);
                onboardingAdvance = () -> showOnboardingStep(getPreferences(MODE_PRIVATE)
                        .getBoolean(PROFILE_SETUP_COMPLETED_KEY, false) ? 4 : 3);
                handler.postDelayed(onboardingAdvance, 1200);
            });
        }
        parent.addView(group);
        onboardingChoiceStatus = text("", 13, palette.muted, Typeface.BOLD);
        onboardingChoiceStatus.setGravity(android.view.Gravity.CENTER);
        onboardingChoiceStatus.setPadding(0, dp(5), 0, dp(4));
        onboardingChoiceStatus.setVisibility(View.GONE);
        parent.addView(onboardingChoiceStatus, new LinearLayout.LayoutParams(-1, -2));
    }

    private void requestOnboardingNotifications() {
        if (Build.VERSION.SDK_INT < 33 || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            getPreferences(MODE_PRIVATE).edit().remove(NOTIFICATION_PERMISSION_DENIED_KEY).apply();
            getSharedPreferences("rollcall_notification_state", MODE_PRIVATE).edit().putBoolean("enabled", true).apply();
            UpdatePushNotifications.subscribeIfAllowed(this);
            showOnboardingStep(2);
        } else {
            boolean deniedBefore = getPreferences(MODE_PRIVATE).getBoolean(NOTIFICATION_PERMISSION_DENIED_KEY, false);
            if (deniedBefore && !shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS)) {
                Intent settings = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                settings.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                startActivity(settings);
                return;
            }
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, ONBOARDING_NOTIFICATION_REQUEST);
        }
    }

    private void startMyCamuConnection() {
        if (onboardingAdvance != null) handler.removeCallbacks(onboardingAdvance);
        onboardingAdvance = null;
        onboardingStarted = true;
        getPreferences(MODE_PRIVATE).edit().putBoolean(ONBOARDING_STARTED_KEY, true).apply();
        showAppScreen(webPage);
        if (webView != null) webView.requestFocus();
        handler.removeCallbacks(routeMonitor);
        handler.post(routeMonitor);
    }

    private FirebaseUser currentCloudUser() {
        return BuildConfig.MYCAMU_ONLY ? null : FirebaseAuth.getInstance().getCurrentUser();
    }

    private void signOutCloudAccountIfConfigured() {
        if (!BuildConfig.MYCAMU_ONLY) FirebaseAuth.getInstance().signOut();
    }

    private void unsubscribeCloudPushIfConfigured() {
        if (!BuildConfig.MYCAMU_ONLY)
            com.google.firebase.messaging.FirebaseMessaging.getInstance().unsubscribeFromTopic("app_updates");
    }

    private FrameLayout buildMyCamuConsentPage() {
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(CANVAS);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        page.addView(layout, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(8), dp(20), dp(8));
        TextView back = text("‹", 30, INK, Typeface.NORMAL);
        back.setGravity(android.view.Gravity.CENTER);
        back.setContentDescription("Not now. Return to MyCamu sign-in");
        back.setOnClickListener(v -> deferMyCamuConsent());
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView headerTitle = text("MYCAMU CONNECTION", 11, MUTED, Typeface.BOLD);
        headerTitle.setLetterSpacing(.08f);
        LinearLayout.LayoutParams headerTitleParams = new LinearLayout.LayoutParams(0, -2, 1f);
        headerTitleParams.leftMargin = dp(8);
        header.addView(headerTitle, headerTitleParams);
        layout.addView(header);

        ScrollView scroll = new ScrollView(this);
        NativeMotion.enableScrollDissolve(scroll, dp(24));
        scroll.setFillViewport(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(12), dp(24), dp(20));
        scroll.addView(content);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView title = text("Review access.", 35, INK, Typeface.BOLD);
        title.setLetterSpacing(-.035f);
        content.addView(title);
        TextView intro = text("Your MyCamu sign-in worked. Choose whether Rollcall can read the student details below before it opens your dashboard.",
                14, MUTED, Typeface.NORMAL);
        intro.setLineSpacing(dp(3), 1f);
        content.addView(intro, topMargin(-1, -2, 8));

        LinearLayout account = new LinearLayout(this);
        account.setGravity(android.view.Gravity.CENTER_VERTICAL);
        account.setPadding(dp(14), dp(13), dp(14), dp(13));
        account.setBackground(background(palette.button, palette.border, palette.cardRadius));
        LinearLayout.LayoutParams accountParams = new LinearLayout.LayoutParams(-1, -2);
        accountParams.topMargin = dp(20);
        content.addView(account, accountParams);
        TextView accountMark = text("M", 17, palette.highlight, Typeface.BOLD);
        accountMark.setGravity(android.view.Gravity.CENTER);
        accountMark.setBackground(background(palette.focusSurface, palette.focusBorder, palette.controlRadius));
        account.addView(accountMark, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout accountCopy = new LinearLayout(this);
        accountCopy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams accountCopyParams = new LinearLayout.LayoutParams(0, -2, 1f);
        accountCopyParams.leftMargin = dp(12);
        account.addView(accountCopy, accountCopyParams);
        accountCopy.addView(text("MyCamu student account", 14, palette.buttonText, Typeface.BOLD));
        accountCopy.addView(text("Signed in on this device", 12, palette.buttonText, Typeface.NORMAL), topMargin(-1, -2, 3));
        TextView connected = text("CONNECTED", 10, palette.buttonText, Typeface.BOLD);
        account.addView(connected);

        TextView scopeHeading = text("Rollcall will read", 16, INK, Typeface.BOLD);
        content.addView(scopeHeading, topMargin(-1, -2, 22));
        addConsentScope(content, "Student profile", "Name, institution, and roll number when available.");
        addConsentScope(content, "Course attendance", "Course names, attendance totals, and percentages.");
        addConsentScope(content, "Class schedule", "Timetable entries used for the Week view and reminders.");
        addConsentScope(content, "Class history", "Present and absent marks reported by MyCamu.");
        addConsentScope(content, "Leave and OD", "Approval status and mapped class hours.");

        LinearLayout privacy = new LinearLayout(this);
        privacy.setOrientation(LinearLayout.VERTICAL);
        privacy.setPadding(dp(14), dp(13), dp(14), dp(13));
        privacy.setBackground(background(palette.focusSurface, palette.border, palette.controlRadius));
        content.addView(privacy, topMargin(-1, -2, 14));
        privacy.addView(text("Your password stays with MyCamu", 13, INK, Typeface.BOLD));
        TextView privacyText = text("Rollcall does not read or store your password. The data above is saved on this device and can be removed from About & Settings.",
                12, MUTED, Typeface.NORMAL);
        privacyText.setLineSpacing(dp(2), 1f);
        privacy.addView(privacyText, topMargin(-1, -2, 4));

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setPadding(dp(24), dp(10), dp(24), dp(16));
        footer.setBackgroundColor(CANVAS);
        layout.addView(footer, new LinearLayout.LayoutParams(-1, -2));
        myCamuConsentStatus = text("", 12, GREEN, Typeface.BOLD);
        myCamuConsentStatus.setGravity(android.view.Gravity.CENTER);
        myCamuConsentStatus.setVisibility(View.GONE);
        myCamuConsentStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        footer.addView(myCamuConsentStatus, topMargin(-1, -2, 0));
        myCamuConsentButton = onboardingButton("Allow access", HERO, HERO_TEXT, v -> approveMyCamuAccess());
        LinearLayout.LayoutParams allowParams = new LinearLayout.LayoutParams(-1, dp(52));
        allowParams.topMargin = dp(8);
        footer.addView(myCamuConsentButton, allowParams);
        Button notNow = button("Not now");
        notNow.setAllCaps(false);
        notNow.setBackgroundTintList(ColorStateList.valueOf(SECONDARY));
        notNow.setTextColor(INK);
        notNow.setOnClickListener(v -> deferMyCamuConsent());
        LinearLayout.LayoutParams laterParams = new LinearLayout.LayoutParams(-1, dp(48));
        laterParams.topMargin = dp(6);
        footer.addView(notNow, laterParams);
        return page;
    }

    private void addConsentScope(LinearLayout parent, String title, String description) {
        LinearLayout item = new LinearLayout(this);
        item.setGravity(android.view.Gravity.CENTER_VERTICAL);
        item.setPadding(0, dp(8), 0, dp(8));
        TextView check = text("✓", 14, GREEN, Typeface.BOLD);
        check.setGravity(android.view.Gravity.CENTER);
        check.setBackground(background(SECONDARY, BORDER, 100));
        item.addView(check, new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1f);
        copyParams.leftMargin = dp(11);
        item.addView(copy, copyParams);
        copy.addView(text(title, 13, INK, Typeface.BOLD));
        TextView detail = text(description, 11, MUTED, Typeface.NORMAL);
        detail.setLineSpacing(dp(1), 1f);
        copy.addView(detail, topMargin(-1, -2, 2));
        parent.addView(item, new LinearLayout.LayoutParams(-1, -2));
    }

    private void showMyCamuConsent() {
        if (myCamuConsentPage == null) return;
        if (myCamuConsentStatus != null) myCamuConsentStatus.setVisibility(View.GONE);
        if (myCamuConsentButton != null) {
            myCamuConsentButton.setEnabled(true);
            myCamuConsentButton.setText("Allow access");
        }
        showAppScreen(myCamuConsentPage);
    }

    private void approveMyCamuAccess() {
        getPreferences(MODE_PRIVATE).edit().putBoolean(MYCAMU_CONSENT_KEY, true).apply();
        if (connectedOnce) reconnectInProgress = true;
        myCamuConsentButton.setEnabled(false);
        myCamuConsentButton.setText("✓  Access approved");
        myCamuConsentStatus.setText("Access approved. Preparing your dashboard…");
        myCamuConsentStatus.setVisibility(View.VISIBLE);
        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            showAppScreen(webPage);
            showNotificationPrimer();
        }, 600L);
    }

    private void showNotificationPrimer() {
        AlertDialog primer = new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Stay up to date")
                .setMessage(BuildConfig.MYCAMU_ONLY
                        ? "Rollcall can remind you before classes and alert you to GitHub app updates. You can update in place or choose a reminder in 24 hours. You can change notification access in Android Settings."
                        : "Rollcall can remind you before scheduled classes and share important attendance updates, helping you stay on top of your week. You can change this anytime in app settings.")
                .setNegativeButton("Not now", (dialog, which) -> finishNotificationChoice(false))
                .setPositiveButton("Allow notifications", (dialog, which) -> finishNotificationChoice(true))
                .create();
        primer.setOnCancelListener(dialog -> finishNotificationChoice(false));
        primer.show();
    }

    private void finishNotificationChoice(boolean enabled) {
        if (enabled && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, ONBOARDING_NOTIFICATION_REQUEST);
            return;
        }
        getPreferences(MODE_PRIVATE).edit().remove(NOTIFICATION_PERMISSION_DENIED_KEY).apply();
        getSharedPreferences("rollcall_notification_state", MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply();
        if (enabled) UpdatePushNotifications.subscribeIfAllowed(this);
        else unsubscribeCloudPushIfConfigured();
        syncAttendance(true);
    }

    private void deferMyCamuConsent() {
        initialSyncAttempted = true;
        reconnectAttempted = true;
        if (webStatus != null) webStatus.setText("Access was not approved. Rollcall has not read your MyCamu data. You can review access later.");
        showAppScreen(webPage);
    }

    private View buildThemePreview(int index) {
        AppPalette preview = AppPalette.get(true, index, index == colorThemeIndex ? customAccentColor : 0);
        ThemeTypography fonts = ThemeTypography.load(this, index);
        boolean selected = colorThemeIndex == index;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setPadding(dp(RollcallSpacing.SPACE_3), dp(RollcallSpacing.SPACE_3),
                dp(RollcallSpacing.SPACE_3), dp(RollcallSpacing.SPACE_3));
        card.setMinimumHeight(dp(120));
        GradientDrawable cardShape = new GradientDrawable();
        cardShape.setColor(preview.surface);
        cardShape.setCornerRadius(dp(preview.cardRadius));
        cardShape.setStroke(dp(selected ? 2 : 1), selected ? preview.highlight : preview.border);
        card.setBackground(cardShape);
        card.setFocusable(true);
        card.setClickable(true);
        card.setContentDescription(preview.name + " theme, " + fontNameForUi(index)
                + (selected ? ", selected" : ", select"));
        card.addView(themePreviewText(preview.name, 13, preview.ink, fonts.bodyBold));
        TextView heading = themePreviewText("Your attendance", 11, preview.muted, fonts.editorial);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(RollcallSpacing.SPACE_2);
        card.addView(heading, headingParams);
        TextView statistic = themePreviewText("87.5%", 21, preview.ink, fonts.bodyBold);
        card.addView(statistic);
        TextView selectedLabel = themePreviewText(selected ? "Selected ✓" : fontNameForUi(index),
                10, selected ? preview.highlight : preview.muted, fonts.body);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.topMargin = dp(RollcallSpacing.SPACE_1);
        card.addView(selectedLabel, detailParams);
        card.setOnClickListener(v -> selectTheme(index));
        return card;
    }

    private String fontNameForUi(int index) {
        return index == AppPalette.VEYL || BuildConfig.DEBUG ? AppPalette.fontNameFor(index) : "SF Pro · Compact · Mono · New York";
    }

    private TextView themePreviewText(String value, float size, int color, Typeface face) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,
                palette.themeIndex == AppPalette.VEYL && size >= 28 ? Math.min(size, 30) : size);
        view.setTextColor(color);
        view.setTypeface(face);
        view.setFontFeatureSettings("tnum");
        view.setIncludeFontPadding(true);
        return view;
    }

    private void selectTheme(int index) {
        int next = AppPalette.normalizeIndex(index);
        if (next == colorThemeIndex) return;
        colorThemeIndex = next;
        getPreferences(MODE_PRIVATE).edit().putInt(COLOR_THEME_KEY, next).apply();
        refreshPaletteSurfaces();

        Toast.makeText(this, palette.name + " applied", Toast.LENGTH_SHORT).show();
    }

    private LinearLayout buildThemeGallery() {
        LinearLayout gallery = new LinearLayout(this);
        gallery.setOrientation(LinearLayout.VERTICAL);
        LinearLayout firstRow = new LinearLayout(this);
        LinearLayout secondRow = new LinearLayout(this);
        firstRow.setOrientation(LinearLayout.HORIZONTAL);
        secondRow.setOrientation(LinearLayout.HORIZONTAL);
        gallery.addView(buildThemePreview(AppPalette.SIGNAL));
        int[] otherThemes = {AppPalette.CUPERTINO, AppPalette.GRAPHITE,
                AppPalette.ATELIER, AppPalette.VEYL};
        for (int i = 0; i < otherThemes.length; i++) {
            View preview = buildThemePreview(otherThemes[i]);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i % 2 == 0) params.rightMargin = dp(RollcallSpacing.SPACE_2);
            else params.leftMargin = dp(RollcallSpacing.SPACE_2);
            (i < 2 ? firstRow : secondRow).addView(preview, params);
        }
        gallery.addView(firstRow, topMargin(-1, -2, RollcallSpacing.SPACE_3));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(-1, -2);
        second.topMargin = dp(RollcallSpacing.SPACE_2);
        gallery.addView(secondRow, second);
        return gallery;
    }

    private View buildAccentPickerRow() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(10), dp(10));
        row.setBackground(background(palette.focusSurface, palette.focusBorder, 14));
        row.setFocusable(true);
        row.setClickable(true);
        TextView swatch = text("●", 24, customAccentColor == 0 ? palette.button : customAccentColor, Typeface.BOLD);
        swatch.setGravity(android.view.Gravity.CENTER);
        row.addView(swatch, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(text(customAccentColor == 0 ? "Choose a custom color" : "Custom accent",
                14, INK, Typeface.BOLD));
        labels.addView(text(String.format(Locale.US, "#%06X", (customAccentColor == 0
                ? palette.button : customAccentColor) & 0x00FFFFFF), 11, MUTED, Typeface.NORMAL),
                topMargin(-1, -2, 3));
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, -2, 1f);
        labelParams.leftMargin = dp(10);
        row.addView(labels, labelParams);
        TextView action = text("EDIT  →", 11, HIGHLIGHT, Typeface.BOLD);
        row.addView(action);
        row.setContentDescription("Choose custom accent color. Current color "
                + String.format(Locale.US, "#%06X", (customAccentColor == 0
                ? palette.button : customAccentColor) & 0x00FFFFFF));
        row.setOnClickListener(v -> showCustomColorPicker());
        return row;
    }

    private void showCustomColorPicker() {
        int initial = customAccentColor == 0 ? palette.button : customAccentColor;
        ColorPickerView picker = new ColorPickerView(this, initial);
        AlertDialog dialog = new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Choose accent color")
                .setView(picker)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Reset", null)
                .setPositiveButton("Apply", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                if (!picker.hasValidColor()) return;
                customAccentColor = picker.getColor();
                getPreferences(MODE_PRIVATE).edit().putInt(CUSTOM_ACCENT_KEY, customAccentColor).apply();
                refreshPaletteSurfaces();
                dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                customAccentColor = 0;
                getPreferences(MODE_PRIVATE).edit().remove(CUSTOM_ACCENT_KEY).apply();
                refreshPaletteSurfaces();
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private void refreshPaletteSurfaces() {
        applyTheme();

        if (dashboard != null && dashboard.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) dashboard.getParent();
            int position = parent.indexOfChild(dashboard);
            int visibility = dashboard.getVisibility();
            ViewGroup.LayoutParams params = dashboard.getLayoutParams();
            parent.removeView(dashboard);
            dashboard = buildDashboardView();
            dashboard.setVisibility(visibility);
            parent.addView(dashboard, position, params);
        }
        if (aboutPage != null && aboutPage.getVisibility() == View.VISIBLE) showAbout();
        if (onboardingPage != null && onboardingPage.getVisibility() == View.VISIBLE && onboardingStep == 4)
            showOnboardingStep(4);
    }

    private void chooseTarget() {
        final int[] selected = {(int) Math.round(attendanceTarget)};
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(22), dp(20), dp(22), dp(8));
        content.setBackground(background(SURFACE, 0, 20));

        content.addView(text("Attendance target", 21, INK, Typeface.BOLD));
        TextView description = text("Choose the minimum you want to maintain.", 13, MUTED, Typeface.NORMAL);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(5);
        content.addView(description, descriptionParams);

        TextView value = text(selected[0] + "%", 42, INK, Typeface.BOLD);
        value.setGravity(android.view.Gravity.CENTER);
        value.setPadding(0, dp(16), 0, dp(4));
        content.addView(value, new LinearLayout.LayoutParams(-1, -2));

        SeekBar slider = new SeekBar(this);
        slider.setMax(50);
        slider.setProgress(selected[0] - 50);
        slider.setProgressTintList(ColorStateList.valueOf(palette.themeIndex == AppPalette.VEYL ? HIGHLIGHT : HERO));
        slider.setThumbTintList(ColorStateList.valueOf(palette.themeIndex == AppPalette.VEYL ? HIGHLIGHT : HERO));
        content.addView(slider, new LinearLayout.LayoutParams(-1, dp(42)));

        LinearLayout scale = new LinearLayout(this);
        scale.setOrientation(LinearLayout.HORIZONTAL);
        TextView min = text("50%", 11, MUTED, Typeface.NORMAL);
        TextView mid = text("75%", 11, MUTED, Typeface.NORMAL);
        TextView max = text("100%", 11, MUTED, Typeface.NORMAL);
        scale.addView(min, new LinearLayout.LayoutParams(0, -2, 1));
        mid.setGravity(android.view.Gravity.CENTER);
        scale.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
        max.setGravity(android.view.Gravity.RIGHT);
        scale.addView(max, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(scale);

        TextView quickLabel = text("Quick targets", 12, MUTED, Typeface.BOLD);
        LinearLayout.LayoutParams quickLabelParams = new LinearLayout.LayoutParams(-1, -2);
        quickLabelParams.topMargin = dp(18);
        content.addView(quickLabel, quickLabelParams);
        LinearLayout presets = new LinearLayout(this);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        presets.setGravity(android.view.Gravity.CENTER_VERTICAL);
        presets.setPadding(0, dp(8), 0, dp(4));
        int[] presetValues = {60, 70, 75, 80, 90};
        TextView[] presetViews = new TextView[presetValues.length];
        for (int i = 0; i < presetValues.length; i++) {
            final int preset = presetValues[i];
            TextView chip = text(preset + "%", 12, INK, Typeface.BOLD);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(dp(5), dp(10), dp(5), dp(10));
            boolean active = preset == selected[0];
            chip.setTextColor(active ? HERO_TEXT : INK);
            chip.setBackground(background(active ? HERO : SECONDARY, 0, 12));
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) chipParams.leftMargin = dp(5);
            presets.addView(chip, chipParams);
            presetViews[i] = chip;
            chip.setOnClickListener(v -> slider.setProgress(preset - 50));
        }
        content.addView(presets);
        TextView hint = text("Courses below this mark will be highlighted on your dashboard.", 12, MUTED, Typeface.NORMAL);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = dp(12);
        content.addView(hint, hintParams);

        int dialogTheme = cloudDialogTheme();
        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme).setView(content).create();
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = dp(20);
        content.addView(actions, actionsParams);

        Button cancel = new Button(this);
        cancel.setText("Cancel");
        cancel.setAllCaps(false);
        cancel.setTypeface(appTypeface(), Typeface.BOLD);
        cancel.setTextColor(INK);
        cancel.setMinWidth(0);
        cancel.setMinHeight(dp(48));
        cancel.setPadding(0, 0, 0, 0);
        cancel.setBackground(background(SECONDARY, 0, 12));
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        cancelParams.rightMargin = dp(6);
        actions.addView(cancel, cancelParams);
        cancel.setOnClickListener(v -> dialog.dismiss());

        Button save = new Button(this);
        save.setText("Save");
        save.setAllCaps(false);
        save.setTypeface(appTypeface(), Typeface.BOLD);
        save.setTextColor(HERO_TEXT);
        save.setMinWidth(0);
        save.setMinHeight(dp(48));
        save.setPadding(0, 0, 0, 0);
        save.setBackground(background(HERO, 0, 12));
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(0, dp(48), 1f);
        saveParams.leftMargin = dp(6);
        actions.addView(save, saveParams);
        save.setOnClickListener(v -> {
            attendanceTarget = selected[0];
            getPreferences(MODE_PRIVATE).edit().putInt("attendance_target", (int) attendanceTarget).apply();
            if (settingsTargetValue != null) settingsTargetValue.setText((int) attendanceTarget + "%   EDIT →");
            AttendanceEventNotifier.setTargetBaseline(this, LiveSnapshotStore.get().attendance, (int) attendanceTarget);
            expandedCourses.clear();
            render(LiveSnapshotStore.get());
            dialog.dismiss();
        });

        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private void update(int target) {
                selected[0] = target;
                value.setText(target + "%");
                for (int i = 0; i < presetViews.length; i++) {
                    boolean active = presetValues[i] == target;
                    presetViews[i].setTextColor(active ? HERO_TEXT : INK);
                    presetViews[i].setBackground(background(active ? HERO : SECONDARY, 0, 12));
                }
            }
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { update(progress + 50); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        slider.setProgress(selected[0] - 50);
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(background(SURFACE, BORDER, 20));
        dialog.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(32),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void setClassRemindersEnabled(boolean enabled) {
        if (enabled && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, REMINDER_PERMISSION_REQUEST);
            return;
        }
        classRemindersEnabled = enabled;
        ClassReminderScheduler.setEnabled(this, enabled);
        updateReminderSettings();
        render(LiveSnapshotStore.get());
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == ONBOARDING_NOTIFICATION_REQUEST) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            getPreferences(MODE_PRIVATE).edit().putBoolean(NOTIFICATION_PERMISSION_DENIED_KEY, !granted).apply();
            getSharedPreferences("rollcall_notification_state", MODE_PRIVATE).edit().putBoolean("enabled", granted).apply();
            if (granted)
                UpdatePushNotifications.subscribeIfAllowed(this);
            else unsubscribeCloudPushIfConfigured();
            if (onboardingStarted) syncAttendance(true);
            else showOnboardingStep(2);
            return;
        }
        if (requestCode != REMINDER_PERMISSION_REQUEST) return;
        classRemindersEnabled = grantResults.length > 0
                && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
        ClassReminderScheduler.setEnabled(this, classRemindersEnabled);
        updateReminderSettings();
        ReleaseUpdateWorker.schedule(this);
        ReleaseUpdateNotifier.check(this);
        render(LiveSnapshotStore.get());
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean("restore_about_settings", aboutPage != null && aboutPage.getVisibility() == View.VISIBLE);
        outState.putBoolean("restore_profile_account", profilePage != null && profilePage.getVisibility() == View.VISIBLE);
        super.onSaveInstanceState(outState);
    }

    private void saveProfile(JSONObject profile) {
        if (profile == null) return;
        studentName = profile.optString("name", "").trim();
        instituteName = profile.optString("institute", "").trim();
        rollNumber = profile.optString("rollNo", "").trim();
        rollNumberLabel = profile.optString("rollLabel", "Roll No.").trim();
        getPreferences(MODE_PRIVATE).edit()
                .putString("student_name", studentName)
                .putString("institute_name", instituteName)
                .putString("roll_number", rollNumber)
                .putString("roll_number_label", rollNumberLabel)
                .apply();
        render(LiveSnapshotStore.get());
    }

    private ScrollView buildAboutPage() {
        ScrollView scroll = new ScrollView(this);
        NativeMotion.enableScrollDissolve(scroll, dp(24));
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(CANVAS);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(RollcallSpacing.SPACE_5), dp(RollcallSpacing.SPACE_5),
                dp(RollcallSpacing.SPACE_5), dp(30));
        scroll.addView(page);

        Button back = button(palette.themeIndex == AppPalette.VEYL ? "Back to dashboard" : "←  BACK TO DASHBOARD");
        back.setBackgroundTintList(ColorStateList.valueOf(SECONDARY));
        back.setTextColor(INK);
        back.setOnClickListener(v -> showDashboard());
        page.addView(back, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView eyebrow = text("06 / CONTROL ROOM", 10, HIGHLIGHT, Typeface.BOLD);
        eyebrow.setLetterSpacing(.12f);
        eyebrow.setPadding(0, dp(24), 0, dp(8));
        if (palette.themeIndex != AppPalette.VEYL) page.addView(eyebrow);
        TextView title = text(palette.themeIndex == AppPalette.VEYL ? "Settings" : "Settings.", 35, INK, Typeface.BOLD);
        title.setTypeface(themeTypography.display, Typeface.BOLD);
        title.setPadding(0, 0, 0, dp(3));
        page.addView(title);
        TextView subtitle = text("Make this your space.", 14, MUTED, Typeface.NORMAL);
        subtitle.setPadding(0, 0, 0, dp(16));
        page.addView(subtitle);

        LinearLayout settings = cardContainer();
        settings.addView(text(palette.themeIndex == AppPalette.VEYL ? "Preferences" : "APP PREFERENCES / 01", 11, HIGHLIGHT, Typeface.BOLD));
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        modeRow.setPadding(0, dp(8), 0, 0);
        LinearLayout modeCopy = new LinearLayout(this);
        modeCopy.setOrientation(LinearLayout.VERTICAL);
        modeCopy.addView(text("Appearance", 15, INK, Typeface.BOLD));
        TextView modeHint = text("Dark appearance · " + palette.name + " · "
                + fontNameForUi(colorThemeIndex), 12, MUTED, Typeface.NORMAL);
        LinearLayout.LayoutParams modeHintParams = new LinearLayout.LayoutParams(-1, -2);
        modeHintParams.topMargin = dp(4);
        modeCopy.addView(modeHint, modeHintParams);
        modeRow.addView(modeCopy, new LinearLayout.LayoutParams(0, -2, 1));
        modeRow.setContentDescription("Appearance. Dark mode. Current theme: " + palette.name);
        settings.addView(modeRow);
        LinearLayout.LayoutParams themeGalleryParams = new LinearLayout.LayoutParams(-1, -2);
        themeGalleryParams.topMargin = dp(RollcallSpacing.SPACE_3);
        settings.addView(buildThemeGallery(), themeGalleryParams);
        settings.addView(buildAccentPickerRow(), topMargin(-1, -2, RollcallSpacing.SPACE_3));
        LinearLayout targetRow = new LinearLayout(this);
        targetRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        targetRow.setPadding(0, dp(12), 0, dp(4));
        LinearLayout targetCopy = new LinearLayout(this);
        targetCopy.setOrientation(LinearLayout.VERTICAL);
        targetCopy.addView(text("Attendance target", 15, INK, Typeface.BOLD));
        targetCopy.addView(text("Your minimum attendance goal.", 12, MUTED, Typeface.NORMAL), topMargin(-1, -2, 4));
        targetRow.addView(targetCopy, new LinearLayout.LayoutParams(0, -2, 1));
        settingsTargetValue = text((int) attendanceTarget + "%   EDIT →", 12, HERO_TEXT, Typeface.BOLD);
        settingsTargetValue.setGravity(android.view.Gravity.CENTER);
        settingsTargetValue.setPadding(dp(12), dp(10), dp(12), dp(10));
        settingsTargetValue.setBackground(background(HERO, 0, 10));
        targetRow.addView(settingsTargetValue, new LinearLayout.LayoutParams(-2, dp(44)));
        targetRow.setOnClickListener(v -> chooseTarget());
        targetRow.setFocusable(true);
        targetRow.setContentDescription("Attendance target " + (int) attendanceTarget + " percent. Edit");
        settings.addView(targetRow);
        LinearLayout reminderRow = new LinearLayout(this);
        reminderRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        reminderRow.setPadding(0, dp(8), 0, 0);
        LinearLayout reminderCopy = new LinearLayout(this);
        reminderCopy.setOrientation(LinearLayout.VERTICAL);
        reminderCopy.addView(text("Class reminders", 15, INK, Typeface.BOLD));
        reminderPermissionHint = text("A quiet reminder 10 minutes before each class.", 12, MUTED, Typeface.NORMAL);
        LinearLayout.LayoutParams reminderHintParams = new LinearLayout.LayoutParams(-1, -2);
        reminderHintParams.topMargin = dp(4);
        reminderCopy.addView(reminderPermissionHint, reminderHintParams);
        LinearLayout.LayoutParams eventHintParams = new LinearLayout.LayoutParams(-1, -2);
        eventHintParams.topMargin = dp(4);
        reminderCopy.addView(text("Attendance, OD, schedule, and sync alerts follow Android notification settings.", 11, MUTED, Typeface.NORMAL), eventHintParams);
        reminderRow.addView(reminderCopy, new LinearLayout.LayoutParams(-1, -2));
        settings.addView(reminderRow);
        reminderBell = new BellToggleView(this, SECONDARY, HERO, INK, HERO_TEXT, themeTypography.bodyBold);
        reminderBell.setChecked(classRemindersEnabled);
        reminderBell.onToggle(() -> {
            if (classRemindersEnabled) confirmDisableReminders();
            else setClassRemindersEnabled(true);
        });
        LinearLayout.LayoutParams reminderBellParams = new LinearLayout.LayoutParams(-1, dp(52));
        reminderBellParams.topMargin = dp(8);
        settings.addView(reminderBell, reminderBellParams);
        notificationSettingsButton = button("Manage Android notifications");
        notificationSettingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(intent);
        });
        LinearLayout.LayoutParams notificationSettingsParams = new LinearLayout.LayoutParams(-1, dp(48));
        notificationSettingsParams.topMargin = dp(8);
        settings.addView(notificationSettingsButton, notificationSettingsParams);
        Button testNotification = button("Test class reminder");
        testNotification.setOnClickListener(v -> {
            if (!ClassReminderScheduler.canNotify(this) || !classRemindersEnabled) {
                Toast.makeText(this, "Enable class reminders and allow notifications first.", Toast.LENGTH_LONG).show();
                return;
            }
            Intent test = new Intent(this, ClassReminderReceiver.class)
                    .setAction(ClassReminderScheduler.ACTION_REMINDER)
                    .setData(android.net.Uri.parse("rollcall://class-reminder/test"))
                    .putExtra("id", 0x524354).putExtra("course", "Test reminder")
                    .putExtra("starts_at", System.currentTimeMillis() + 600_000L)
                    .putExtra("location", "Example room");
            android.app.PendingIntent pending = android.app.PendingIntent.getBroadcast(this, 0x524354, test,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
            android.app.AlarmManager alarms = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            if (alarms == null) {
                Toast.makeText(this, "Could not schedule the test.", Toast.LENGTH_LONG).show();
                return;
            }
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())
                alarms.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 10_000L, pending);
            else alarms.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 10_000L, pending);
            Toast.makeText(this, "Test scheduled. Leave the app to check the pop-up.", Toast.LENGTH_LONG).show();
        });
        LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(-1, dp(48));
        testParams.topMargin = dp(8);
        settings.addView(testNotification, testParams);
        if (Build.VERSION.SDK_INT >= 31) {
            Button exactAlarmSettings = button("Allow reminders at the scheduled time");
            exactAlarmSettings.setOnClickListener(v -> startActivity(new Intent(
                    android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse("package:" + getPackageName()))));
            LinearLayout.LayoutParams exactParams = new LinearLayout.LayoutParams(-1, dp(48));
            exactParams.topMargin = dp(8);
            settings.addView(exactAlarmSettings, exactParams);
        }
        if (Build.VERSION.SDK_INT >= 26) {
            Button reminderSettings = button("Class reminder pop-up settings");
            reminderSettings.setOnClickListener(v -> {
                android.app.NotificationManager manager = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (manager != null) manager.createNotificationChannel(new android.app.NotificationChannel(
                        "class_reminders", "Class reminders", android.app.NotificationManager.IMPORTANCE_HIGH));
                Intent intent = new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
                intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                intent.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, "class_reminders");
                startActivity(intent);
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(48));
            params.topMargin = dp(8);
            settings.addView(reminderSettings, params);
            Button scheduleSettings = button("Schedule change pop-up settings");
            scheduleSettings.setOnClickListener(v -> {
                ClassAttendanceNotifier.ensureChannels(this);
                Intent intent = new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS);
                intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                intent.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, "schedule_updates");
                startActivity(intent);
            });
            LinearLayout.LayoutParams scheduleParams = new LinearLayout.LayoutParams(-1, dp(48));
            scheduleParams.topMargin = dp(8);
            settings.addView(scheduleSettings, scheduleParams);
        }
        page.addView(settings);
        updateReminderSettings();

        String versionLabel = "Version";
        try { versionLabel += " " + getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        TextView version = text(versionLabel, 12, MUTED, Typeface.NORMAL);
        version.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams versionParams = new LinearLayout.LayoutParams(-1, -2);
        versionParams.topMargin = dp(8);
        versionParams.bottomMargin = dp(8);
        page.addView(version, versionParams);

        LinearLayout project = cardContainer();
        project.setBackground(background(palette.raisedSurface, palette.border, palette.cardRadius));
        project.addView(text(palette.themeIndex == AppPalette.VEYL ? "About Rollcall" : "ABOUT / THE PROJECT", 11, HIGHLIGHT, Typeface.BOLD));
        TextView description = text("Attendance and timetable", 22, INK, Typeface.BOLD);
        description.setPadding(0, dp(8), 0, 0);
        project.addView(description);
        TextView privacy = text("Rollcall connects your real attendance, timetable, and goals. Your academic data stays yours; Rollcall is an independent project and is not affiliated with your institution or service provider.", 12, MUTED, Typeface.NORMAL);
        privacy.setPadding(0, dp(10), 0, 0);
        project.addView(privacy);
        page.addView(project);

        LinearLayout author = cardContainer();
        LinearLayout.LayoutParams authorParams = new LinearLayout.LayoutParams(-1, -2);
        authorParams.topMargin = dp(12);
        page.addView(author, authorParams);
        author.addView(text("BUILT BY", 12, MUTED, Typeface.BOLD));
        TextView githubProfile = linkText("GitHub · @inianexe");
        githubProfile.setPadding(0, dp(8), 0, dp(4));
        githubProfile.setOnClickListener(v -> openUrl("https://github.com/inianexe"));
        author.addView(githubProfile);
        TextView repository = linkText("View the Rollcall project");
        repository.setPadding(0, dp(4), 0, 0);
        repository.setOnClickListener(v -> openUrl("https://github.com/inianexe/Rollcall"));
        author.addView(repository);
        Button update = button("Check for updates");
        LinearLayout.LayoutParams updateParams = new LinearLayout.LayoutParams(-1, dp(48));
        updateParams.topMargin = dp(14);
        author.addView(update, updateParams);
        update.setOnClickListener(v -> {
            update.setEnabled(false);
            update.setText("Checking GitHub…");
            ReleaseUpdateNotifier.checkNow(this, (release, error) -> {
                update.setEnabled(true);
                update.setText("Check for updates");
                if (release != null) ReleaseUpdateNotifier.openUpdate(this, release);
                else Toast.makeText(this, error.isEmpty() ? "You’re up to date." : error, Toast.LENGTH_SHORT).show();
            });
        });

        LinearLayout legal = cardContainer();
        LinearLayout.LayoutParams legalParams = new LinearLayout.LayoutParams(-1, -2);
        legalParams.topMargin = dp(12);
        page.addView(legal, legalParams);
        legal.addView(text("PRIVACY & TERMS", 12, MUTED, Typeface.BOLD));
        TextView privacyPolicy = linkText("Privacy policy");
        privacyPolicy.setPadding(0, dp(8), 0, dp(4));
        privacyPolicy.setOnClickListener(v -> openUrl("https://github.com/inianexe/Rollcall/blob/main/PRIVACY.md"));
        legal.addView(privacyPolicy);
        TextView termsOfUse = linkText("Terms of use");
        termsOfUse.setPadding(0, dp(4), 0, 0);
        termsOfUse.setOnClickListener(v -> openUrl("https://github.com/inianexe/Rollcall/blob/main/TERMS.md"));
        legal.addView(termsOfUse);

        return scroll;
    }

    private ScrollView buildProfilePage() {
        ScrollView scroll = new ScrollView(this);
        NativeMotion.enableScrollDissolve(scroll, dp(24));
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(CANVAS);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(RollcallSpacing.SPACE_5), dp(RollcallSpacing.SPACE_5),
                dp(RollcallSpacing.SPACE_5), dp(30));
        scroll.addView(page);

        Button back = button("←  BACK TO HOME");
        back.setBackgroundTintList(ColorStateList.valueOf(SECONDARY));
        back.setTextColor(INK);
        back.setOnClickListener(v -> showDashboard());
        page.addView(back, new LinearLayout.LayoutParams(-1, dp(48)));
        TextView title = text("Profile & account", 30, INK, Typeface.BOLD);
        title.setTypeface(themeTypography.display, Typeface.BOLD);
        title.setPadding(0, dp(24), 0, dp(6));
        page.addView(title);
        page.addView(text("Your student identity and Rollcall web access.", 14, MUTED, Typeface.NORMAL),
                topMargin(-1, -2, 0));

        LinearLayout identity = cardContainer();
        LinearLayout.LayoutParams identityParams = new LinearLayout.LayoutParams(-1, -2);
        identityParams.topMargin = dp(16);
        page.addView(identity, identityParams);
        identity.addView(text("STUDENT PROFILE", 12, HIGHLIGHT, Typeface.BOLD));
        LinearLayout photoRow = new LinearLayout(this);
        photoRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        photoRow.setPadding(0, dp(12), 0, dp(12));
        profilePhotoView = new ImageView(this);
        profilePhotoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable photoShape = new GradientDrawable();
        photoShape.setShape(GradientDrawable.OVAL);
        photoShape.setColor(SECONDARY);
        profilePhotoView.setBackground(photoShape);
        profilePhotoView.setClipToOutline(true);
        profilePhotoView.setContentDescription("Your profile photo");
        profilePhotoView.setImageBitmap(profilePhoto);
        photoRow.addView(profilePhotoView, new LinearLayout.LayoutParams(dp(72), dp(72)));
        LinearLayout photoActions = new LinearLayout(this);
        photoActions.setOrientation(LinearLayout.VERTICAL);
        photoActions.setPadding(dp(14), 0, 0, 0);
        Button changePhoto = button(profilePhoto == null ? "Add profile photo" : "Change photo");
        changePhoto.setOnClickListener(v -> openProfilePhotoPicker());
        photoActions.addView(changePhoto, new LinearLayout.LayoutParams(-1, dp(46)));
        TextView photoHint = text("Stored only on this device.", 12, MUTED, Typeface.NORMAL);
        photoActions.addView(photoHint, topMargin(-1, -2, 5));
        photoRow.addView(photoActions, new LinearLayout.LayoutParams(0, -2, 1));
        identity.addView(photoRow);
        profilePhotoView.setVisibility(profilePhoto == null ? View.GONE : View.VISIBLE);
        identity.addView(text("DISPLAY NAME", 11, MUTED, Typeface.BOLD), topMargin(-1, -2, 8));
        EditText profileNameField = newDisplayNameField(displayName, "Add a display name");
        identity.addView(profileNameField, topMargin(-1, dp(52), 5));
        Button saveName = button("Save display name");
        saveName.setOnClickListener(v -> {
            if (!saveDisplayName(profileNameField.getText().toString())) {
                profileNameField.setError("Enter a display name");
                return;
            }
            Toast.makeText(this, "Display name updated", Toast.LENGTH_SHORT).show();
            showProfile();
        });
        identity.addView(saveName, topMargin(-1, dp(46), 6));
        if (!studentName.isEmpty() && !studentName.equals(displayName))
            identity.addView(text("MyCamu name · " + studentName, 13, MUTED, Typeface.NORMAL), topMargin(-1, -2, 10));
        if (!rollNumber.isEmpty()) identity.addView(text(rollNumberLabel + "  " + rollNumber,
                14, MUTED, Typeface.NORMAL), topMargin(-1, -2, 4));
        if (!instituteName.isEmpty()) identity.addView(text(instituteName,
                13, MUTED, Typeface.NORMAL), topMargin(-1, -2, 4));
        if (studentName.isEmpty() && rollNumber.isEmpty() && instituteName.isEmpty()) {
            identity.addView(text("Connect MyCamu to load your student details.", 13, MUTED, Typeface.NORMAL),
                    topMargin(-1, -2, 4));
        }

        if (!BuildConfig.MYCAMU_ONLY) {
        LinearLayout cloud = cardContainer();
        LinearLayout.LayoutParams cloudParams = new LinearLayout.LayoutParams(-1, -2);
        cloudParams.topMargin = dp(12);
        page.addView(cloud, cloudParams);
        cloud.addView(text("ROLLCALL WEB ACCOUNT", 12, MUTED, Typeface.BOLD));
        FirebaseUser cloudUser = currentCloudUser();
        boolean cloudPhoneLinked = cloudUser != null && CloudAccountClient.deviceId(this).equals(
                getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).getString("registered_device_id", ""));
        TextView cloudInfo = text(cloudUser == null
                        ? "Optional. Create an account to securely view your synced Rollcall snapshot on the web."
                        : cloudUser.getEmail() + (cloudUser.isEmailVerified()
                        ? (cloudPhoneLinked ? " · phone linked" : " · connect this phone")
                        : " · verify email to connect"),
                13, MUTED, Typeface.NORMAL);
        cloudInfo.setPadding(0, dp(8), 0, dp(8));
        cloud.addView(cloudInfo);
        Button cloudButton = button(cloudUser == null ? "Sign in or create account" : "Manage web account");
        cloudButton.setOnClickListener(v -> showCloudAccountDialog());
        cloud.addView(cloudButton, new LinearLayout.LayoutParams(-1, dp(48)));
        Button scanWebButton = button("Scan QR to sign in on web");
        scanWebButton.setEnabled(cloudPhoneLinked);
        scanWebButton.setOnClickListener(v -> startWebSignInScan());
        LinearLayout.LayoutParams scanWebParams = new LinearLayout.LayoutParams(-1, dp(48));
        scanWebParams.topMargin = dp(8);
        cloud.addView(scanWebButton, scanWebParams);
        if (!cloudPhoneLinked) {
            TextView scanHint = text("Sign in and connect this phone before scanning a web sign-in code.",
                    11, MUTED, Typeface.NORMAL);
            scanHint.setPadding(0, dp(5), 0, 0);
            cloud.addView(scanHint);
        }
        TextView cloudPrivacy = text("Your MyCamu password is never sent to Rollcall. A verified email and this app are required. Attendance, schedule, leave/OD and KCT marks are encrypted in transit and stored on Rollcall’s cloud service for the web mirror. This is not end-to-end encryption.",
                12, MUTED, Typeface.NORMAL);
        cloudPrivacy.setPadding(0, dp(8), 0, 0);
        cloud.addView(cloudPrivacy);
        }

        LinearLayout data = cardContainer();
        LinearLayout.LayoutParams dataParams = new LinearLayout.LayoutParams(-1, -2);
        dataParams.topMargin = dp(12);
        page.addView(data, dataParams);
        data.addView(text("SAVED MYCAMU DATA", 12, MUTED, Typeface.BOLD));
        TextView dataDescription = text("Disconnect this account and remove saved attendance, timetable, history, and profile details from this device.",
                13, INK, Typeface.NORMAL);
        data.addView(dataDescription, topMargin(-1, -2, 7));
        Button clear = button("DELETE / DISCONNECT");
        clear.setTextColor(RED);
        clear.setBackgroundTintList(ColorStateList.valueOf(SECONDARY));
        clear.setOnClickListener(v -> confirmClearSavedData());
        data.addView(clear, topMargin(-1, dp(48), 10));
        return scroll;
    }

    private int cloudDialogTheme() {
        return palette.themeIndex == AppPalette.VEYL ? R.style.RollcallDialogVeyl
                : darkTheme ? R.style.RollcallDialogDark : R.style.RollcallDialogLight;
    }

    /** Rollcall-owned account actions use a tactile branded sheet; no provider pages are restyled. */
    private void showCloudAccountDialog() {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseUser existing = currentCloudUser();
        if (existing == null) { showCloudCredentials(false); return; }
        final boolean verified = existing.isEmailVerified();
        String[] labels = verified
                ? new String[]{"Connect this phone", "Delete Rollcall cloud account", "Sign out"}
                : new String[]{"Resend verification", "Delete Rollcall account", "Sign out"};
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(22), dp(18), dp(22), dp(22));
        sheet.setBackground(background(SURFACE, BORDER, 20));
        View handle = new View(this);
        handle.setBackground(background(MUTED, 0, 100));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(38), dp(4));
        handleParams.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        sheet.addView(handle, handleParams);
        sheet.addView(text("ROLLCALL / ACCOUNT", 11, darkTheme ? HERO : INK, Typeface.BOLD),
                topMargin(-1, -2, 22));
        sheet.addView(text("Your web account.", 22, INK, Typeface.BOLD),
                topMargin(-1, -2, 6));
        String accountAddress = existing.getEmail();
        if (accountAddress != null && !accountAddress.isEmpty()) {
            TextView account = text(accountAddress, 12, MUTED, Typeface.NORMAL);
            account.setMaxLines(2);
            sheet.addView(account, topMargin(-1, -2, 6));
        }
        final AlertDialog dialog = new AlertDialog.Builder(this, cloudDialogTheme()).setView(sheet).create();
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            boolean destructive = labels[i].startsWith("Delete");
            LinearLayout line = new LinearLayout(this);
            line.setGravity(android.view.Gravity.CENTER_VERTICAL);
            line.setPadding(dp(14), 0, dp(14), 0);
            line.setMinimumHeight(dp(56));
            line.setBackground(background(destructive ? SECONDARY : SURFACE,
                    destructive ? RED : BORDER, 12));
            TextView name = text(labels[i], 14, destructive ? RED : INK, Typeface.BOLD);
            line.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            line.addView(text("↗", 17, destructive ? RED : MUTED, Typeface.BOLD));
            LinearLayout.LayoutParams lineParams = topMargin(-1, -2, 8);
            if (i == 0) lineParams.topMargin = dp(22);
            sheet.addView(line, lineParams);
            line.setClickable(true);
            line.setFocusable(true);
            line.setOnClickListener(view -> {
                dialog.dismiss();
                if (!verified) {
                    if (index == 0) existing.sendEmailVerification().addOnCompleteListener(task ->
                            Toast.makeText(this, task.isSuccessful() ? "Verification email sent."
                                    : "Could not send verification email.", Toast.LENGTH_LONG).show());
                    else if (index == 1) confirmCloudAccountDelete();
                    else if (index == 2) signOutCloudAccount();
                } else {
                    if (index == 0) registerCloudDevice(null);
                    else if (index == 1) confirmCloudAccountDelete();
                    else if (index == 2) signOutCloudAccount();
                }
            });
        }
        TextView close = text("Close", 14, MUTED, Typeface.BOLD);
        close.setGravity(android.view.Gravity.CENTER);
        close.setMinHeight(dp(48));
        close.setOnClickListener(v -> dialog.dismiss());
        sheet.addView(close, topMargin(-1, -2, 12));
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setGravity(android.view.Gravity.BOTTOM);
            dialog.getWindow().setBackgroundDrawable(background(SURFACE, BORDER, 20));
            dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            if (Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled())
                dialog.getWindow().setWindowAnimations(R.style.RollcallSheetAnimation);
        }
    }

    private void showCloudCredentials(boolean create) {
        if (BuildConfig.MYCAMU_ONLY) return;
        if (currentCloudUser() != null) { showCloudAccountDialog(); return; }
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(24), dp(12), dp(24), dp(4));
        Button google = button("Continue with Google");
        google.setTextColor(INK);
        google.setBackground(background(SURFACE, BORDER, 10));
        fields.addView(google, new LinearLayout.LayoutParams(-1, dp(52)));
        TextView orEmail = text("OR CONTINUE WITH EMAIL", 10, MUTED, Typeface.BOLD);
        orEmail.setGravity(android.view.Gravity.CENTER);
        fields.addView(orEmail, topMargin(-1, dp(34), 8));
        TextView emailLabel = text("EMAIL ADDRESS", 11, MUTED, Typeface.BOLD);
        fields.addView(emailLabel, topMargin(-1, -2, 8));
        EditText email = new EditText(this);
        styleCloudCredentialField(email, "you@example.com");
        email.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setAutofillHints(View.AUTOFILL_HINT_EMAIL_ADDRESS);
        email.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(-1, dp(52));
        emailParams.topMargin = dp(5);
        fields.addView(email, emailParams);
        TextView passwordLabel = text("PASSWORD", 11, MUTED, Typeface.BOLD);
        LinearLayout.LayoutParams passwordLabelParams = topMargin(-1, -2, 14);
        fields.addView(passwordLabel, passwordLabelParams);
        EditText password = new EditText(this);
        styleCloudCredentialField(password, "8 characters minimum");
        password.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setAutofillHints(View.AUTOFILL_HINT_PASSWORD);
        password.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams passwordParams = new LinearLayout.LayoutParams(-1, dp(52));
        passwordParams.topMargin = dp(5);
        fields.addView(password, passwordParams);
        AlertDialog credentialsDialog = new AlertDialog.Builder(this, cloudDialogTheme()).setTitle(create ? "Create Rollcall account" : "Sign in to Rollcall")
                .setMessage("Your verified email protects the web copy of your Rollcall data. Use a password you do not use for MyCamu.")
                .setView(fields)
                .setPositiveButton(create ? "Create account" : "Sign in", (d, w) -> {
                    if (create) cloudCreateAccount(email.getText().toString().trim(), password.getText().toString());
                    else cloudSignIn(email.getText().toString().trim(), password.getText().toString());
                })
                .setNeutralButton(create ? "Have an account?" : "No account?", (d, w) -> showCloudCredentials(!create))
                .setNegativeButton("Not now", null).create();
        google.setOnClickListener(v -> {
            credentialsDialog.dismiss();
            startGoogleSignIn();
        });
        credentialsDialog.show();
    }

    private void startGoogleSignIn() {
        if (BuildConfig.MYCAMU_ONLY) return;
        String serverClientId = getString(R.string.google_sign_in_server_client_id);
        if (serverClientId.isEmpty()) {
            Toast.makeText(this, "Google sign-in is not configured for this build yet.", Toast.LENGTH_LONG).show();
            return;
        }
        GetGoogleIdOption googleOption = new GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build();
        CredentialManager.create(this).getCredentialAsync(this, request, new android.os.CancellationSignal(),
                command -> handler.post(command), new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override public void onResult(GetCredentialResponse result) {
                        authenticateWithGoogle(result.getCredential());
                    }

                    @Override public void onError(GetCredentialException error) {
                        if (error.getMessage() == null || !error.getMessage().toLowerCase(Locale.ROOT).contains("cancel"))
                            Toast.makeText(MainActivity.this, "Google sign-in could not start. "
                                    + (error.getMessage() == null ? "Try again." : error.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void authenticateWithGoogle(Credential credential) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            Toast.makeText(this, "Google did not return a sign-in credential. Try again.", Toast.LENGTH_LONG).show();
            return;
        }
        GoogleIdTokenCredential googleCredential = GoogleIdTokenCredential.createFrom(credential.getData());
        String selectedEmail = googleCredential.getId();
        if (selectedEmail == null || !android.util.Patterns.EMAIL_ADDRESS.matcher(selectedEmail).matches()) {
            Toast.makeText(this, "Google did not return a valid email address. Choose an account again.", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Continue with this account?")
                .setMessage("Rollcall will use " + selectedEmail + ". Confirm the address before creating or connecting a Rollcall account.")
                .setPositiveButton("Continue", (dialog, which) -> finishGoogleAuthentication(googleCredential))
                .setNegativeButton("Choose another", (dialog, which) -> startGoogleSignIn())
                .setNeutralButton("Cancel", null)
                .show();
    }

    private void finishGoogleAuthentication(GoogleIdTokenCredential googleCredential) {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseAuth.getInstance().signInWithCredential(
                GoogleAuthProvider.getCredential(googleCredential.getIdToken(), null))
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        String reason = task.getException() == null ? "Try again." : task.getException().getLocalizedMessage();
                        Toast.makeText(this, "Google sign-in failed. " + reason, Toast.LENGTH_LONG).show();
                        return;
                    }
                    FirebaseUser user = task.getResult().getUser();
                    if (user == null || !user.isEmailVerified()) {
                        Toast.makeText(this, "Google did not verify this email address.", Toast.LENGTH_LONG).show();
                        signOutCloudAccountIfConfigured();
                        return;
                    }
                    if (onboardingGoogleSignIn) {
                        com.google.firebase.auth.AdditionalUserInfo accountInfo = task.getResult().getAdditionalUserInfo();
                        onboardingNewGoogleAccount = accountInfo != null && accountInfo.isNewUser();
                        if (!onboardingNewGoogleAccount) showReturningGoogleAccount(user, true);
                    }
                    registerCloudDevice(null);
                });
    }

    private void showReturningGoogleAccount(FirebaseUser user, boolean linking) {
        String googleName = cleanDisplayName(user.getDisplayName());
        String confirmedName = !cleanDisplayName(displayName).isEmpty() ? cleanDisplayName(displayName)
                : !cleanDisplayName(studentName).isEmpty() ? cleanDisplayName(studentName)
                : !googleName.isEmpty() ? googleName : "Rollcall account";
        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        LinearLayout profileCard = new LinearLayout(this);
        profileCard.setGravity(android.view.Gravity.CENTER_VERTICAL);
        profileCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        profileCard.setBackground(background(palette.focusSurface, palette.focusBorder, 16));
        FrameLayout photo = new FrameLayout(this);
        GradientDrawable photoShape = new GradientDrawable();
        photoShape.setShape(GradientDrawable.OVAL);
        photoShape.setColor(palette.surface);
        photoShape.setStroke(dp(1), palette.focusBorder);
        photo.setBackground(photoShape);
        TextView initials = text(confirmedName.substring(0, 1).toUpperCase(Locale.ROOT),
                19, palette.ink, Typeface.BOLD);
        initials.setGravity(android.view.Gravity.CENTER);
        photo.addView(initials, new FrameLayout.LayoutParams(-1, -1));
        if (profilePhoto != null) {
            ImageView savedPhoto = new ImageView(this);
            savedPhoto.setImageBitmap(profilePhoto);
            savedPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
            savedPhoto.setBackground(photoShape);
            savedPhoto.setClipToOutline(true);
            photo.addView(savedPhoto, new FrameLayout.LayoutParams(-1, -1));
        }
        profileCard.addView(photo, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12), 0, 0, 0);
        TextView name = text(confirmedName, 15, palette.ink, Typeface.BOLD);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        copy.addView(name);
        TextView email = text(user.getEmail() == null ? "Verified Google account" : user.getEmail(),
                12, palette.muted, Typeface.NORMAL);
        email.setSingleLine(true);
        email.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        copy.addView(email, topMargin(-1, -2, 3));
        profileCard.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));
        details.addView(profileCard, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout status = new LinearLayout(this);
        status.setGravity(android.view.Gravity.CENTER_VERTICAL);
        status.setPadding(dp(2), dp(12), dp(2), 0);
        ProgressBar progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        progress.setVisibility(linking ? View.VISIBLE : View.GONE);
        status.addView(progress, new LinearLayout.LayoutParams(dp(18), dp(18)));
        returningAccountStatus = text(linking ? "Linking this phone…" : "Your MyCamu connection stays separate.",
                12, palette.muted, Typeface.NORMAL);
        LinearLayout.LayoutParams statusTextParams = new LinearLayout.LayoutParams(0, -2, 1f);
        statusTextParams.leftMargin = linking ? dp(10) : 0;
        status.addView(returningAccountStatus, statusTextParams);
        details.addView(status);
        details.setPadding(dp(24), dp(6), dp(24), 0);
        AlertDialog confirmation = new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Welcome back")
                .setView(details)
                .setNegativeButton("Cancel", (dialog, which) -> {
                    signOutCloudAccountIfConfigured();
                    onboardingNewGoogleAccount = false;
                })
                .setPositiveButton("Continue", (dialog, which) -> {
                    onboardingNewGoogleAccount = false;
                    showOnboardingStep(5);
                })
                .create();
        confirmation.show();
        returningAccountDialog = confirmation;
        confirmation.setOnDismissListener(ignored -> {
            if (returningAccountDialog == confirmation) {
                returningAccountDialog = null;
                returningAccountContinue = null;
                returningAccountStatus = null;
            }
        });
        if (confirmation.getWindow() != null) {
            int width = Math.min(dp(420), getResources().getDisplayMetrics().widthPixels - dp(40));
            confirmation.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
        returningAccountContinue = confirmation.getButton(AlertDialog.BUTTON_POSITIVE);
        returningAccountContinue.setEnabled(!linking);
        confirmation.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!linking);
        confirmation.setCancelable(!linking);
        confirmation.setCanceledOnTouchOutside(!linking);
    }

    private void returningAccountLinkComplete() {
        if (returningAccountDialog == null || !returningAccountDialog.isShowing()) return;
        if (returningAccountStatus != null) returningAccountStatus.setText("Account confirmed. Your MyCamu connection stays separate.");
        if (returningAccountContinue != null) returningAccountContinue.setEnabled(true);
        returningAccountDialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
        returningAccountDialog.setCancelable(true);
        returningAccountDialog.setCanceledOnTouchOutside(true);
    }

    private void dismissReturningAccountDialog() {
        if (returningAccountDialog != null) returningAccountDialog.dismiss();
        returningAccountDialog = null;
        returningAccountContinue = null;
        returningAccountStatus = null;
    }

    private void styleCloudCredentialField(EditText field, String hint) {
        field.setSingleLine(true);
        field.setTextColor(INK);
        field.setHintTextColor(MUTED);
        field.setTextSize(15);
        field.setTypeface(appTypeface);
        field.setHint(hint);
        field.setPadding(dp(14), 0, dp(14), 0);
        field.setBackground(background(SURFACE, BORDER, 10));
        field.setMinHeight(dp(52));
    }

    private void cloudCreateAccount(String email, String password) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.length() < 8) {
            Toast.makeText(this, "Enter a valid email and a password with at least 8 characters.", Toast.LENGTH_LONG).show();
            return;
        }
        new Thread(() -> {
            try {
                CloudAccountClient.startEmailSignup(email);
                runOnUiThread(() -> promptCloudSignupCode(email, password));
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this, error.getMessage() == null
                        ? "Could not send the verification email." : error.getMessage(), Toast.LENGTH_LONG).show());
            }
        }, "rollcall-signup-email").start();
    }

    private void promptCloudSignupCode(String email, String password) {
        EditText code = new EditText(this);
        styleCloudCredentialField(code, "6-digit code");
        code.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), 0);
        content.addView(text("We sent a one-time code to " + email + ". Your Rollcall account will be created only after the code is verified.",
                14, MUTED, Typeface.NORMAL), new LinearLayout.LayoutParams(-1, -2));
        content.addView(code, topMargin(-1, dp(54), 14));
        AlertDialog dialog = new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Verify your email")
                .setView(content)
                .setPositiveButton("Verify & create account", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String value = code.getText().toString().trim();
            if (!value.matches("[0-9]{6}")) {
                code.setError("Enter the six-digit code from your email.");
                return;
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            new Thread(() -> {
                try {
                    CloudAccountClient.completeEmailSignup(email, value, password);
                    runOnUiThread(() -> {
                        dialog.dismiss();
                        getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).edit().putBoolean("registration_pending", true).apply();
                        Toast.makeText(this, "Email verified and account created. Sign in to connect this phone.", Toast.LENGTH_LONG).show();
                        if (connectedOnce) showProfile();
                    });
                } catch (Exception error) {
                    runOnUiThread(() -> {
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                        code.setError(error.getMessage() == null ? "Could not verify this code." : error.getMessage());
                    });
                }
            }, "rollcall-signup-verify").start();
        }));
        dialog.show();
    }

    private void cloudSignIn(String email, String password) {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) { Toast.makeText(this, task.getException() == null ? "Sign-in failed." : task.getException().getMessage(), Toast.LENGTH_LONG).show(); return; }
            FirebaseUser user = task.getResult().getUser();
            if (user == null) return;
            if (!user.isEmailVerified()) {
                user.sendEmailVerification();
                Toast.makeText(this, "Verify your email before connecting the web dashboard.", Toast.LENGTH_LONG).show();
                if (connectedOnce) showProfile();
            } else registerCloudDevice(null);
        });
    }

    private void registerCloudDevice(String emailCode) {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseUser user = currentCloudUser();
        if (user == null || !user.isEmailVerified()) return;
        new Thread(() -> {
            try {
                String token = Tasks.await(user.getIdToken(true), 20, TimeUnit.SECONDS).getToken();
                String fcm = Tasks.await(FirebaseMessaging.getInstance().getToken(), 20, TimeUnit.SECONDS);
                CloudAccountClient.registerDevice(token, CloudAccountClient.deviceId(this), fcm, emailCode);
                getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).edit().putBoolean("registration_pending", false).putString("registered_device_id", CloudAccountClient.deviceId(this)).apply();
                CloudAccountClient.enqueueSnapshotSync(this);
                runOnUiThread(() -> {
                    Toast.makeText(this, "This phone is linked to your Rollcall web account.", Toast.LENGTH_LONG).show();
                    if (!onboardingGoogleSignIn) {
                        showProfile();
                    } else if (onboardingNewGoogleAccount) {
                        dismissReturningAccountDialog();
                        onboardingGoogleSignIn = false;
                        onboardingNewGoogleAccount = false;
                        displayName = user.getDisplayName() == null ? "" : user.getDisplayName();
                        showOnboardingStep(3);
                    } else {
                        onboardingGoogleSignIn = false;
                        if (returningAccountDialog == null || !returningAccountDialog.isShowing())
                            showReturningGoogleAccount(user, false);
                        else returningAccountLinkComplete();
                    }
                });
            } catch (Exception error) {
                if (error instanceof CloudAccountClient.ApiException
                        && "email_confirmation_required".equals(((CloudAccountClient.ApiException) error).code)) {
                    try {
                        String token = Tasks.await(user.getIdToken(true), 20, TimeUnit.SECONDS).getToken();
                        CloudAccountClient.sendDeviceReplacementCode(token);
                        runOnUiThread(() -> {
                            dismissReturningAccountDialog();
                            promptDeviceReplacementCode(user.getEmail(), null);
                        });
                    } catch (Exception sendError) {
                        String message = sendError.getMessage() == null ? "Could not send the confirmation email." : sendError.getMessage();
                        runOnUiThread(() -> {
                            dismissReturningAccountDialog();
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                        });
                    }
                } else if (error instanceof CloudAccountClient.ApiException
                        && "email_code_invalid".equals(((CloudAccountClient.ApiException) error).code)) {
                    runOnUiThread(() -> {
                        dismissReturningAccountDialog();
                        promptDeviceReplacementCode(user.getEmail(), "That code did not match. Check the email and try again.");
                    });
                } else if (error instanceof CloudAccountClient.ApiException
                        && "email_code_expired".equals(((CloudAccountClient.ApiException) error).code)) {
                    try {
                        String token = Tasks.await(user.getIdToken(true), 20, TimeUnit.SECONDS).getToken();
                        CloudAccountClient.sendDeviceReplacementCode(token);
                        runOnUiThread(() -> {
                            dismissReturningAccountDialog();
                            promptDeviceReplacementCode(user.getEmail(), "That code expired or reached its attempt limit. A fresh code has been emailed to you.");
                        });
                    } catch (Exception sendError) {
                        String message = sendError.getMessage() == null ? "Could not send a new confirmation code." : sendError.getMessage();
                        runOnUiThread(() -> {
                            dismissReturningAccountDialog();
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                        });
                    }
                } else {
                    String message = error.getMessage() == null ? "Could not connect this phone." : error.getMessage();
                    runOnUiThread(() -> {
                        dismissReturningAccountDialog();
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    });
                }
            }
        }, "rollcall-cloud-device").start();
    }

    private void promptDeviceReplacementCode(String emailAddress, String problem) {
        EditText code = new EditText(this);
        code.setSingleLine(true);
        code.setTextColor(INK);
        code.setHintTextColor(MUTED);
        code.setHint("6-digit code");
        code.setTextSize(18);
        code.setTypeface(appBoldTypeface);
        code.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        code.setPadding(dp(14), 0, dp(14), 0);
        code.setBackground(background(SURFACE, BORDER, 10));
        code.setMinHeight(dp(52));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), 0);
        TextView detail = text("We sent a one-time confirmation code to " + (emailAddress == null ? "your verified email" : emailAddress)
                + ". It expires in 10 minutes. Enter it here to link this phone; your previous web sessions will then be signed out.", 13, MUTED, Typeface.NORMAL);
        detail.setLineSpacing(dp(3), 1f);
        content.addView(detail);
        if (problem != null) {
            TextView error = text(problem, 12, RED, Typeface.BOLD);
            content.addView(error, topMargin(-1, -2, 8));
        }
        LinearLayout.LayoutParams codeParams = new LinearLayout.LayoutParams(-1, dp(54));
        codeParams.topMargin = dp(14);
        content.addView(code, codeParams);
        AlertDialog dialog = new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Check your email")
                .setView(content)
                .setPositiveButton("Link this phone", null)
                .setNeutralButton("Open email", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                String value = code.getText().toString().trim();
                if (!value.matches("[0-9]{6}")) { code.setError("Enter the six-digit code from the email."); return; }
                dialog.dismiss();
                registerCloudDevice(value);
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view -> {
                try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_EMAIL)); }
                catch (android.content.ActivityNotFoundException ignoredError) { }
            });
        });
        dialog.show();
    }

    private void signOutCloudAccount() {
        new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Sign out and start over?")
                .setMessage(BuildConfig.MYCAMU_ONLY
                        ? "This removes Rollcall’s local data and MyCamu session from this phone, then returns to the welcome screen."
                        : "This clears Rollcall’s saved data and provider sessions from this phone, then returns to the welcome screen. Your Rollcall account and cloud snapshot remain available when you sign in again.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Sign out and clear", (dialog, which) -> resetForLogout())
                .show();
    }

    private void resetForLogout() {
        WorkManager work = WorkManager.getInstance(getApplicationContext());
        work.cancelUniqueWork("mycamu-attendance-sync");
        work.cancelUniqueWork("rollcall-cloud-snapshot");
        handler.removeCallbacks(routeMonitor);
        handler.removeCallbacks(pollResult);
        handler.removeCallbacks(syncTimeout);
        handler.removeCallbacks(scanKctAcademicPage);
        syncInProgress = false;
        if (webView != null) {
            webView.stopLoading();
            webView.clearHistory();
            webView.clearCache(true);
            webView.loadUrl("about:blank");
        }
        if (kctWebView != null) {
            kctWebView.stopLoading();
            kctWebView.clearHistory();
            kctWebView.clearCache(true);
            kctWebView.loadUrl("about:blank");
        }
        ClassReminderScheduler.setEnabled(this, false);
        android.app.NotificationManager notifications = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (notifications != null) notifications.cancelAll();
        unsubscribeCloudPushIfConfigured();
        signOutCloudAccountIfConfigured();
        if (!BuildConfig.MYCAMU_ONLY) CredentialManager.create(this).clearCredentialStateAsync(new ClearCredentialStateRequest(),
                new android.os.CancellationSignal(), command -> handler.post(command),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override public void onResult(Void result) { }
                    @Override public void onError(ClearCredentialException error) { }
                });
        android.webkit.CookieManager cookies = android.webkit.CookieManager.getInstance();
        cookies.removeAllCookies(null);
        cookies.flush();
        android.webkit.WebStorage.getInstance().deleteAllData();
        LiveSnapshotStore.clear(this);
        LeaveAtlasStore.clearAll(this);
        getSharedPreferences("mycamu_sync", MODE_PRIVATE).edit().clear().apply();
        getSharedPreferences("attendance_notice_state", MODE_PRIVATE).edit().clear().apply();
        getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).edit().clear().apply();
        getSharedPreferences("class_reminders", MODE_PRIVATE).edit().clear().apply();
        getSharedPreferences("rollcall_notification_state", MODE_PRIVATE).edit().clear().apply();
        getSharedPreferences("rollcall_announcements", MODE_PRIVATE).edit().clear().apply();
        getPreferences(MODE_PRIVATE).edit().clear().apply();

        connectedOnce = false;
        onboardingStarted = false;
        onboardingStep = 0;
        onboardingGoogleSignIn = false;
        onboardingNewGoogleAccount = false;
        sessionExpired = false;
        initialSyncAttempted = false;
        forceForegroundSync = false;
        hasClassAttendanceSync = false;
        latestClassAttendanceId = latestClassAttendanceName = latestClassAttendanceStatus = "";
        studentName = displayName = instituteName = rollNumber = "";
        rollNumberLabel = "Roll No.";
        profilePhoto = null;
        if (profilePhotoView != null) profilePhotoView.setImageDrawable(null);
        if (onboardingProfilePhotoView != null) onboardingProfilePhotoView.setImageDrawable(null);
        if (dashboardView != null) dashboardView.setProfilePhoto(null);
        syncErrorMessage = "";
        darkTheme = true;
        colorThemeIndex = 0;
        customAccentColor = 0;
        attendanceTarget = 75;
        onboardingAttendanceStyle = "";
        classRemindersEnabled = ClassReminderScheduler.enabled(this);
        applyTheme();
        showAppScreen(onboardingPage);
        showOnboardingStep(0);
        Toast.makeText(this, "Signed out. Rollcall is ready to start again.", Toast.LENGTH_LONG).show();
    }

    private void confirmCloudAccountDelete() {
        FirebaseUser user = currentCloudUser(); if (user == null) return;
        EditText password = new EditText(this); password.setSingleLine(true); password.setInputType(129); password.setHint("Rollcall account password");
        new AlertDialog.Builder(this, cloudDialogTheme()).setTitle("Delete Rollcall cloud account")
                .setMessage("This deletes your Rollcall web account, synced cloud snapshot, and trusted-phone approval. MyCamu and your phone’s local snapshot remain unchanged. This cannot be undone.")
                .setView(password).setPositiveButton("Delete account", (d, w) -> {
                    if (user.getEmail() == null) return;
                    user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), password.getText().toString())).addOnCompleteListener(this, reauth -> {
                        if (!reauth.isSuccessful()) { Toast.makeText(this, "Password check failed. Account was not deleted.", Toast.LENGTH_LONG).show(); return; }
                        new Thread(() -> {
                            try {
                                if (user.isEmailVerified()) {
                                    String token = Tasks.await(user.getIdToken(true), 20, TimeUnit.SECONDS).getToken();
                                    CloudAccountClient.deleteCloudAccount(token);
                                }
                                Tasks.await(user.delete(), 20, TimeUnit.SECONDS);
                                signOutCloudAccountIfConfigured();
                                runOnUiThread(() -> { Toast.makeText(this, "Rollcall cloud account deleted. Your phone data is unchanged.", Toast.LENGTH_LONG).show(); showProfile(); });
                            } catch (Exception error) { runOnUiThread(() -> Toast.makeText(this, "Could not delete the account. Try again while online.", Toast.LENGTH_LONG).show()); }
                        }, "rollcall-delete-account").start();
                    });
                }).setNegativeButton("Cancel", null).show();
    }

    private void showPendingWebCode(String challengeId) {
        if (BuildConfig.MYCAMU_ONLY) return;
        if (challengeId == null || challengeId.isEmpty()) return;
        FirebaseUser user = currentCloudUser(); if (user == null || !user.isEmailVerified()) { Toast.makeText(this, "Sign in to your Rollcall account to retrieve the web code.", Toast.LENGTH_LONG).show(); return; }
        new Thread(() -> {
            try {
                String token = Tasks.await(user.getIdToken(false), 20, TimeUnit.SECONDS).getToken();
                JSONObject result = CloudAccountClient.fetchPendingCode(token, CloudAccountClient.deviceId(this), challengeId);
                runOnUiThread(() -> {
                    String value = result.optString("code", "");
                    if (!value.matches("[0-9]{6}")) {
                        Toast.makeText(this, "The web sign-in code is unavailable. Request a new one in your browser.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    CodeSlotsView slots = new CodeSlotsView(this, SECONDARY, INK, HERO);
                    AlertDialog dialog = new AlertDialog.Builder(this, cloudDialogTheme())
                            .setTitle("Web sign-in code")
                            .setMessage("Copy this six-digit code into your browser. It expires in 5 minutes.")
                            .setView(slots)
                            .setPositiveButton("Copy code", (d, which) -> {
                                android.content.ClipData clip = android.content.ClipData.newPlainText("Rollcall web code", value);
                                if (Build.VERSION.SDK_INT >= 33) {
                                    android.os.PersistableBundle extras = new android.os.PersistableBundle();
                                    extras.putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true);
                                    clip.getDescription().setExtras(extras);
                                }
                                ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(clip);
                            })
                            .setNegativeButton("Done", null).create();
                    dialog.show();
                    dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
                    slots.setCode(value);
                });
            } catch (Exception error) { runOnUiThread(() -> Toast.makeText(this, "The web sign-in code expired or this is not the trusted phone.", Toast.LENGTH_LONG).show()); }
        }, "rollcall-web-code").start();
    }

    private void startWebSignInScan() {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseUser user = currentCloudUser();
        String linkedId = getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).getString("registered_device_id", "");
        if (user == null || !user.isEmailVerified() || !CloudAccountClient.deviceId(this).equals(linkedId)) {
            Toast.makeText(this, "Connect this phone to your verified Rollcall account first.", Toast.LENGTH_LONG).show();
            return;
        }
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build();
        GmsBarcodeScanning.getClient(this, options).startScan()
                .addOnSuccessListener(barcode -> previewWebSignIn(user, barcode.getRawValue()))
                .addOnFailureListener(error -> Toast.makeText(this, "QR scanner is unavailable. Try again when Google Play services is ready.", Toast.LENGTH_LONG).show());
    }

    private void previewWebSignIn(FirebaseUser user, String rawValue) {
        if (BuildConfig.MYCAMU_ONLY) return;
        WebLoginQr.Payload challenge = WebLoginQr.parse(rawValue);
        if (challenge == null) {
            Toast.makeText(this, "That is not a valid Rollcall web sign-in code.", Toast.LENGTH_LONG).show();
            return;
        }
        new Thread(() -> {
            try {
                String token = Tasks.await(user.getIdToken(true), 20, TimeUnit.SECONDS).getToken();
                JSONObject preview = CloudAccountClient.previewWebSignIn(token, CloudAccountClient.deviceId(this), challenge);
                long expiresAt = preview.optLong("expiresAt", 0);
                if (expiresAt <= System.currentTimeMillis() / 1000L) throw new IllegalStateException("This sign-in code expired. Refresh it in the browser.");
                String browser = preview.optString("browserLabel", "A browser");
                runOnUiThread(() -> confirmWebSignIn(user, challenge, browser));
            } catch (Exception error) {
                String text = error.getMessage() == null ? "This code expired or is not for your trusted Rollcall account." : error.getMessage();
                runOnUiThread(() -> Toast.makeText(this, text, Toast.LENGTH_LONG).show());
            }
        }, "rollcall-web-qr-preview").start();
    }

    private void confirmWebSignIn(FirebaseUser user, WebLoginQr.Payload challenge, String browser) {
        new AlertDialog.Builder(this, cloudDialogTheme())
                .setTitle("Approve web sign-in?")
                .setMessage(browser + " is requesting access to your Rollcall web snapshot. Approve only if you started this request in a browser you control. The code expires in two minutes.")
                .setPositiveButton("Approve sign-in", (dialog, which) -> decideWebSignIn(user, challenge, true))
                .setNeutralButton("Not me", (dialog, which) -> decideWebSignIn(user, challenge, false))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void decideWebSignIn(FirebaseUser user, WebLoginQr.Payload challenge, boolean approve) {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseUser current = currentCloudUser();
        if (current == null || !current.getUid().equals(user.getUid()) || !current.isEmailVerified()) {
            Toast.makeText(this, "Your Rollcall account changed. Sign in again before approving.", Toast.LENGTH_LONG).show();
            return;
        }
        new Thread(() -> {
            try {
                String token = Tasks.await(current.getIdToken(true), 20, TimeUnit.SECONDS).getToken();
                CloudAccountClient.decideWebSignIn(token, CloudAccountClient.deviceId(this), challenge, approve);
                if (approve) CloudAccountClient.enqueueSnapshotSync(this);
                runOnUiThread(() -> Toast.makeText(this,
                        approve ? "Browser approved. Rollcall will finish signing in." : "Sign-in request declined.", Toast.LENGTH_LONG).show());
            } catch (Exception error) {
                String text = error.getMessage() == null ? "Could not update this sign-in request. Refresh the QR code and try again." : error.getMessage();
                runOnUiThread(() -> Toast.makeText(this, text, Toast.LENGTH_LONG).show());
            }
        }, "rollcall-web-qr-decision").start();
    }

    private View holdToConfirm(String labelText, int accent, Runnable confirmed) {
        final long holdMs = 900L;
        FrameLayout control = new FrameLayout(this);
        control.setBackground(background(SURFACE, BORDER, 16));
        control.setFocusable(true);
        control.setClickable(true);
        control.setContentDescription("Hold for one second to " + labelText.toLowerCase(Locale.ROOT)
                + ". Accessibility users can activate this control.");
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        progress.setProgressTintList(ColorStateList.valueOf(accent));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(SECONDARY));
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(-1, dp(4), android.view.Gravity.BOTTOM);
        control.addView(progress, progressParams);
        TextView label = text(labelText, 14, accent, Typeface.BOLD);
        label.setGravity(android.view.Gravity.CENTER);
        control.addView(label, new FrameLayout.LayoutParams(-1, dp(52)));
        final long[] startedAt = {0L};
        final boolean[] complete = {false};
        Runnable[] tick = new Runnable[1];
        Runnable cancel = () -> {
            if (startedAt[0] == 0L || complete[0]) return;
            startedAt[0] = 0L;
            handler.removeCallbacks(tick[0]);
            progress.setProgress(0);
            label.setText(labelText);
            label.setTextColor(accent);
        };
        Runnable start = () -> {
            if (complete[0] || startedAt[0] != 0L) return;
            startedAt[0] = android.os.SystemClock.uptimeMillis();
            label.setText("Keep holding…");
            tick[0].run();
        };
        tick[0] = () -> {
            if (startedAt[0] == 0L || complete[0]) return;
            int value = (int) Math.min(1000, (android.os.SystemClock.uptimeMillis() - startedAt[0]) * 1000L / holdMs);
            progress.setProgress(value);
            if (value >= 1000) {
                complete[0] = true;
                startedAt[0] = 0L;
                label.setText("Confirmed");
                label.setTextColor(accent);
                control.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                confirmed.run();
            } else handler.postDelayed(tick[0], 16L);
        };
        control.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) { start.run(); return true; }
            if (event.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                if (event.getX() < 0 || event.getX() > view.getWidth() || event.getY() < 0 || event.getY() > view.getHeight()) cancel.run();
                return true;
            }
            if (event.getActionMasked() == android.view.MotionEvent.ACTION_UP
                    || event.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) { cancel.run(); return true; }
            return true;
        });
        control.setOnKeyListener((view, keyCode, event) -> {
            if (keyCode != android.view.KeyEvent.KEYCODE_SPACE && keyCode != android.view.KeyEvent.KEYCODE_ENTER) return false;
            if (event.getAction() == android.view.KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) start.run();
            else if (event.getAction() == android.view.KeyEvent.ACTION_UP) cancel.run();
            return true;
        });
        control.setOnClickListener(view -> {
            if (complete[0]) return;
            complete[0] = true;
            handler.removeCallbacks(tick[0]);
            confirmed.run();
        });
        return control;
    }

    private void confirmClearSavedData() {
        int dialogTheme = cloudDialogTheme();
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(16));
        content.setBackground(background(SURFACE, 0, 20));

        content.addView(text("ACCOUNT & DATA", 11, MUTED, Typeface.BOLD));
        TextView title = text("Disconnect MyCamu?", 22, INK, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(6);
        content.addView(title, titleParams);
        TextView description = text("Your MyCamu session and Rollcall data saved on this phone will be removed. You can connect again later.",
                14, MUTED, Typeface.NORMAL);
        description.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(8);
        content.addView(description, descriptionParams);

        LinearLayout removedData = new LinearLayout(this);
        removedData.setOrientation(LinearLayout.VERTICAL);
        removedData.setPadding(dp(12), dp(11), dp(12), dp(11));
        removedData.setBackground(background(SECONDARY, BORDER, 14));
        LinearLayout.LayoutParams removedDataParams = new LinearLayout.LayoutParams(-1, -2);
        removedDataParams.topMargin = dp(16);
        content.addView(removedData, removedDataParams);
        removedData.addView(text("Removed from this device", 13, INK, Typeface.BOLD));
        TextView removedDataDetails = text("Attendance, timetable, class history, profile details, and saved sign-in.",
                12, MUTED, Typeface.NORMAL);
        removedDataDetails.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams removedDataDetailsParams = new LinearLayout.LayoutParams(-1, -2);
        removedDataDetailsParams.topMargin = dp(4);
        removedData.addView(removedDataDetails, removedDataDetailsParams);

        Button keep = onboardingButton("Keep account", HERO, HERO_TEXT, v -> { });
        LinearLayout.LayoutParams keepParams = new LinearLayout.LayoutParams(-1, dp(52));
        keepParams.topMargin = dp(18);
        content.addView(keep, keepParams);
        final AlertDialog[] dialogRef = new AlertDialog[1];
        View disconnect = holdToConfirm("Hold to disconnect and clear data", RED, () -> {
            if (dialogRef[0] != null) dialogRef[0].dismiss();
            clearSavedData();
        });
        LinearLayout.LayoutParams disconnectParams = new LinearLayout.LayoutParams(-1, dp(52));
        disconnectParams.topMargin = dp(8);
        content.addView(disconnect, disconnectParams);

        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme).setView(content).create();
        dialogRef[0] = dialog;
        keep.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(background(SURFACE, BORDER, 20));
            dialog.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(32),
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void clearSavedData() {
        WorkManager.getInstance(getApplicationContext()).cancelUniqueWork("mycamu-attendance-sync");
        ClassReminderScheduler.setEnabled(this, false);
        LiveSnapshotStore.clear(this);
        LeaveAtlasStore.clearAll(this);
        getSharedPreferences("mycamu_sync", MODE_PRIVATE).edit().clear().apply();
        getSharedPreferences("attendance_notice_state", MODE_PRIVATE).edit().clear().apply();
        getPreferences(MODE_PRIVATE).edit().remove(CONNECTED_KEY).remove("student_name").remove("institute_name")
                .remove("roll_number").remove("roll_number_label").remove("last_academic_sync_attempt")
                .remove("last_class_log_sync_attempt").remove(MYCAMU_CONSENT_KEY)
                .remove(ACADEMIC_RECORDS_KEY).remove(INTERNAL_MARKS_KEY).remove(ACADEMIC_UPDATED_KEY)
                .remove(UPCOMING_EXAM_KEY).remove(UPCOMING_EXAMS_KEY).remove(EXAM_SCHEDULE_CHECKED_KEY).apply();
        connectedOnce = false;
        applyTheme();
        sessionExpired = false;
        initialSyncAttempted = false;
        syncInProgress = false;
        handler.removeCallbacks(pollResult);
        hasClassAttendanceSync = false;
        latestClassAttendanceId = latestClassAttendanceName = latestClassAttendanceStatus = "";
        studentName = instituteName = rollNumber = "";
        rollNumberLabel = "Roll No.";
        syncErrorMessage = "";
        showAppScreen(onboardingPage);
        android.webkit.CookieManager.getInstance().removeAllCookies(null);
        android.webkit.CookieManager.getInstance().flush();
        android.webkit.WebStorage.getInstance().deleteAllData();
        if (webView != null) { webView.stopLoading(); webView.loadUrl(HOME); }
    }

    private TextView linkText(String value) {
        TextView link = text(value, 15, GREEN, Typeface.BOLD);
        link.setPaintFlags(link.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        link.setFocusable(true);
        return link;
    }

    private void openUrl(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private void showAbout() {
        if (aboutPage != null && aboutPage.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) aboutPage.getParent();
            int index = parent.indexOfChild(aboutPage);
            parent.removeView(aboutPage);
            aboutPage = buildAboutPage();
            aboutPage.setVisibility(View.GONE);
            parent.addView(aboutPage, index, new FrameLayout.LayoutParams(-1, -1));
        }
        showAppScreen(aboutPage);
    }

    private void showProfile() {
        if (profilePage != null && profilePage.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) profilePage.getParent();
            int index = parent.indexOfChild(profilePage);
            parent.removeView(profilePage);
            profilePage = buildProfilePage();
            profilePage.setVisibility(View.GONE);
            parent.addView(profilePage, index, new FrameLayout.LayoutParams(-1, -1));
        }
        showAppScreen(profilePage);
    }

    private void routeWidgetLaunch(Intent intent) {
        String destination = intent == null ? null : intent.getStringExtra(EXTRA_WIDGET_DESTINATION);
        String extra = EXTRA_WIDGET_DESTINATION;
        if (destination == null) { destination = intent == null ? null : intent.getStringExtra("notification_destination"); extra = "notification_destination"; }
        if (destination == null) return;
        intent.removeExtra(extra);
        long classTime = intent.getLongExtra("notification_class_time", 0);
        intent.removeExtra("notification_class_time");
        if (!connectedOnce) return;
        if ("settings".equals(destination)) {
            showAbout();
            return;
        }
        showDashboard();
        if (dashboardView != null) dashboardView.openNotificationDestination(destination, classTime);
    }

    private void updateReminderSettings() {
        if (reminderBell == null || reminderPermissionHint == null || notificationSettingsButton == null) return;
        reminderBell.setChecked(classRemindersEnabled);
        android.app.NotificationManager manager = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean allowed = ClassReminderScheduler.canNotify(this) && manager != null
                && (Build.VERSION.SDK_INT < 24 || manager.areNotificationsEnabled());
        reminderPermissionHint.setText(allowed
                ? classRemindersEnabled
                    ? "One reminder, normally 10 minutes before class, using your saved timetable."
                    : "Reminders are off. Turn them on for a 10-minute heads-up before class."
                : classRemindersEnabled
                    ? "Rollcall is set to remind you, but Android blocks notifications. Allow them below to receive reminders."
                    : "Reminders are off and Android blocks notifications. Turn them on and allow notifications to get class reminders.");
        if (allowed && classRemindersEnabled && Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager alarms = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            if (alarms != null && !alarms.canScheduleExactAlarms())
                reminderPermissionHint.setText("Android may delay reminders. Allow scheduled alarms below for timely reminders.");
        }
        notificationSettingsButton.setVisibility(View.VISIBLE);
    }

    private void confirmDisableReminders() {
        if (!classRemindersEnabled) return;
        int dialogTheme = cloudDialogTheme();
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(16));
        content.setBackground(background(SURFACE, 0, 20));

        content.addView(text("CLASS REMINDERS", 11, MUTED, Typeface.BOLD));
        TextView title = text("Keep them on?", 22, INK, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(6);
        content.addView(title, titleParams);
        TextView description = text("Get a 10-minute heads-up before each class. We recommend keeping reminders on so you have time to get ready.",
                14, MUTED, Typeface.NORMAL);
        description.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams descriptionParams = new LinearLayout.LayoutParams(-1, -2);
        descriptionParams.topMargin = dp(8);
        content.addView(description, descriptionParams);

        LinearLayout benefit = new LinearLayout(this);
        benefit.setGravity(android.view.Gravity.CENTER_VERTICAL);
        benefit.setPadding(dp(12), dp(10), dp(12), dp(10));
        benefit.setBackground(background(SECONDARY, BORDER, 14));
        LinearLayout.LayoutParams benefitParams = new LinearLayout.LayoutParams(-1, -2);
        benefitParams.topMargin = dp(16);
        content.addView(benefit, benefitParams);
        TextView minutes = text("10m", 15, HERO_TEXT, Typeface.BOLD);
        minutes.setGravity(android.view.Gravity.CENTER);
        minutes.setBackground(background(HERO, 0, 12));
        benefit.addView(minutes, new LinearLayout.LayoutParams(dp(52), dp(44)));
        LinearLayout benefitCopy = new LinearLayout(this);
        benefitCopy.setOrientation(LinearLayout.VERTICAL);
        benefitCopy.setPadding(dp(12), 0, 0, 0);
        benefitCopy.addView(text("Before each class", 14, INK, Typeface.BOLD));
        TextView benefitHint = text("A quiet reminder to help you get ready.", 11, MUTED, Typeface.NORMAL);
        LinearLayout.LayoutParams benefitHintParams = new LinearLayout.LayoutParams(-1, -2);
        benefitHintParams.topMargin = dp(3);
        benefitCopy.addView(benefitHint, benefitHintParams);
        benefit.addView(benefitCopy, new LinearLayout.LayoutParams(0, -2, 1));

        Button keep = onboardingButton("Keep reminders on", HERO, HERO_TEXT, v -> { });
        LinearLayout.LayoutParams keepParams = new LinearLayout.LayoutParams(-1, dp(52));
        keepParams.topMargin = dp(18);
        content.addView(keep, keepParams);
        final AlertDialog[] reminderDialogRef = new AlertDialog[1];
        View turnOff = holdToConfirm("Hold to turn off reminders", RED, () -> {
            if (reminderDialogRef[0] != null) reminderDialogRef[0].dismiss();
            setClassRemindersEnabled(false);
        });
        LinearLayout.LayoutParams turnOffParams = new LinearLayout.LayoutParams(-1, dp(52));
        turnOffParams.topMargin = dp(8);
        content.addView(turnOff, turnOffParams);

        AlertDialog dialog = new AlertDialog.Builder(this, dialogTheme).setView(content).create();
        reminderDialogRef[0] = dialog;
        keep.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(background(SURFACE, BORDER, 20));
            dialog.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(32),
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private LinearLayout buildWebPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(CANVAS);

        TextView overline = text("ROLLCALL / SECURE CONNECTION", 10, HIGHLIGHT, Typeface.BOLD);
        overline.setLetterSpacing(.1f);
        overline.setPadding(dp(22), dp(14), dp(22), dp(4));
        page.addView(overline);
        TextView title = text("Connect your account.", 27, INK, Typeface.BOLD);
        title.setLetterSpacing(-.05f);
        title.setPadding(dp(22), dp(4), dp(22), dp(4));
        page.addView(title);
        webStatus = text(connectedOnce ? "Attendance refreshes every minute while Rollcall is open."
                : "Sign in below. After sign-in, review what Rollcall can read before the first sync.", 13, MUTED, Typeface.NORMAL);
        webStatus.setPadding(dp(22), dp(4), dp(22), dp(12));
        page.addView(webStatus);

        LinearLayout actions = new LinearLayout(this);
        actions.setPadding(dp(22), 0, dp(22), dp(14));
        webSyncButton = button(connectedOnce ? "SYNC ATTENDANCE  ↗" : "CHECK SIGN-IN  ↗");
        webSyncButton.setAllCaps(false);
        webSyncButton.setTextColor(BUTTON_TEXT);
        webSyncButton.setBackgroundTintList(ColorStateList.valueOf(BUTTON));
        webSyncButton.setOnClickListener(v -> syncAttendance(true));
        actions.addView(webSyncButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        dashboardWebButton = button("Dashboard");
        dashboardWebButton.setVisibility(connectedOnce ? View.VISIBLE : View.GONE);
        dashboardWebButton.setBackgroundTintList(ColorStateList.valueOf(SECONDARY));
        dashboardWebButton.setTextColor(INK);
        dashboardWebButton.setOnClickListener(v -> showDashboard());
        actions.addView(dashboardWebButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        page.addView(actions);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (sessionExpired) webStatus.setText("Your MyCamu sign-in has expired. Sign in below; your saved attendance stays on this device.");
                else if (!syncInProgress) webStatus.setText(!connectedOnce
                        ? "Sign in with MyCamu below. After sign-in, review Rollcall's access request."
                        : isCamuPortal(url) ? "Attendance refreshes every minute while Rollcall is open."
                        : "MyCamu loaded. Open Attendance to refresh your courses.");
            }

            @Override public void onReceivedSslError(WebView view, SslErrorHandler error, android.net.http.SslError detail) {
                error.cancel();
                syncErrorMessage = "MyCamu's secure connection could not be verified.";
                showSyncMessage(syncErrorMessage);
            }

            @Override public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) {
                    syncErrorMessage = "MyCamu could not load. Check your connection and retry.";
                    showSyncMessage(syncErrorMessage);
                }
            }

        });
        page.addView(webView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        return page;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private LinearLayout buildKctPortalPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(CANVAS);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(12), dp(20), dp(9));
        TextView back = text("‹", 32, INK, Typeface.NORMAL);
        back.setGravity(android.view.Gravity.CENTER);
        back.setContentDescription("Back to Marks and academics");
        back.setOnClickListener(v -> showDashboard());
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text("KCT / ACADEMICS  ↗", 18, INK, Typeface.BOLD);
        title.setPadding(dp(8), 0, 0, 0);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(header);
        kctPortalStatus = text("Sign in, then open Internal Marks or Completed Courses.", 12, MUTED, Typeface.NORMAL);
        kctPortalStatus.setPadding(dp(22), dp(2), dp(22), dp(12));
        page.addView(kctPortalStatus);
        kctWebView = new WebView(this);
        kctWebView.setBackgroundColor(Color.WHITE);
        kctWebView.getSettings().setJavaScriptEnabled(true);
        kctWebView.getSettings().setDomStorageEnabled(true);
        kctWebView.getSettings().setAllowFileAccess(false);
        kctWebView.getSettings().setAllowContentAccess(false);
        kctWebView.getSettings().setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        kctWebView.setWebChromeClient(new WebChromeClient());
        kctWebView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!"https".equalsIgnoreCase(uri.getScheme())) {
                    kctPortalStatus.setText("The KCT portal requested an insecure page, so Rollcall blocked it.");
                    return true;
                }
                return false;
            }

            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                kctPortalStatus.setText("Signed in? Rollcall is checking your results and next exam.");
                if ("https".equalsIgnoreCase(Uri.parse(url).getScheme())
                        && "portal.kct.ac.in".equalsIgnoreCase(Uri.parse(url).getHost())) {
                    view.evaluateJavascript(KCT_ACADEMIC_EXTRACTOR, MainActivity.this::readKctAcademicRecords);
                    view.evaluateJavascript(KCT_INTERNAL_MARKS_EXTRACTOR, MainActivity.this::readKctInternalMarks);
                    if (BuildConfig.MYCAMU_ONLY)
                        view.evaluateJavascript(KCT_SESSION_STATE, MainActivity.this::onKctSessionStateChecked);
                    else if (kctLoginReturnPending)
                        view.evaluateJavascript(KCT_AUTH_CHECK, MainActivity.this::onKctLoginChecked);
                }
            }

            @Override public void onReceivedSslError(WebView view, SslErrorHandler handler, android.net.http.SslError error) {
                handler.cancel();
                kctPortalStatus.setText("Rollcall could not verify the KCT portal's secure connection.");
            }

            @Override public void onReceivedError(WebView view, WebResourceRequest request, android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) kctPortalStatus.setText("KCT portal could not load. Check your connection and retry.");
            }
        });
        page.addView(kctWebView, new LinearLayout.LayoutParams(-1, 0, 1));
        return page;
    }

    private void showKctPortal() {
        if (BuildConfig.MYCAMU_ONLY) return;
        if (kctWebView == null || kctPortalPage == null) return;
        kctLoginReturnPending = !getPreferences(MODE_PRIVATE).getBoolean("kct_portal_authenticated", false);
        kctSyncStartedAt = System.currentTimeMillis();
        kctWebView.evaluateJavascript("sessionStorage.removeItem('rollcallKctStage');sessionStorage.removeItem('rollcallKctExamUrl');true", null);
        String currentUrl = kctWebView.getUrl();
        if (currentUrl == null || "about:blank".equals(currentUrl)
                || !"portal.kct.ac.in".equalsIgnoreCase(Uri.parse(currentUrl).getHost()))
            kctWebView.loadUrl("https://portal.kct.ac.in/Student_profile");
        showAppScreen(kctPortalPage);
        handler.removeCallbacks(scanKctAcademicPage);
        handler.postDelayed(scanKctAcademicPage, 700L);
    }

    private void onKctLoginChecked(String value) {
        if (!kctLoginReturnPending || !"true".equals(value)) return;
        kctLoginReturnPending = false;
        kctSyncStartedAt = System.currentTimeMillis();
        getPreferences(MODE_PRIVATE).edit().putBoolean("kct_portal_authenticated", true).apply();
        if (kctPortalStatus != null)
            kctPortalStatus.setText("KCT sign-in complete. Rollcall is collecting your results and next exam.");
    }

    private void onKctSessionStateChecked(String value) {
        if (!BuildConfig.MYCAMU_ONLY || isFinishing()) return;
        String state;
        try {
            Object decoded = new org.json.JSONTokener(value == null ? "null" : value).nextValue();
            state = decoded instanceof String ? (String) decoded : "unknown";
        } catch (Exception ignored) {
            state = "unknown";
        }
        if ("signed_out".equals(state)) {
            boolean wasConnected = getPreferences(MODE_PRIVATE).getBoolean("kct_portal_authenticated", false);
            getPreferences(MODE_PRIVATE).edit().putBoolean("kct_portal_authenticated", false)
                    .putBoolean("kct_portal_session_expired", true).apply();
            kctLoginReturnPending = false;
            kctSyncStartedAt = 0;
            if (kctPortalStatus != null)
                kctPortalStatus.setText("Your KCT session ended. Sign in again; saved academic data stays on this phone.");
            if (wasConnected && dashboardView != null) render(LiveSnapshotStore.get());
        } else if ("authenticated".equals(state)) {
            boolean wasConnected = getPreferences(MODE_PRIVATE).getBoolean("kct_portal_authenticated", false);
            getPreferences(MODE_PRIVATE).edit().putBoolean("kct_portal_authenticated", true)
                    .putBoolean("kct_portal_session_expired", false).apply();
            kctLoginReturnPending = false;
            if (!wasConnected) {
                kctSyncStartedAt = System.currentTimeMillis();
                if (kctPortalStatus != null)
                    kctPortalStatus.setText("KCT sign-in restored. Rollcall is checking your saved academic sections.");
                if (dashboardView != null) render(LiveSnapshotStore.get());
            }
        }
    }

    private void readKctInternalMarks(String encoded) {
        if (encoded == null || encoded.equals("null")) return;
        try {
            Object decoded = new org.json.JSONTokener(encoded).nextValue();
            if (decoded instanceof String) decoded = new org.json.JSONTokener((String) decoded).nextValue();
            if (!(decoded instanceof JSONObject)) return;
            JSONObject response = (JSONObject) decoded;
            JSONArray rows = response.optJSONArray("records");
            if (!response.optBoolean("marksPage")) return;
            if (!response.optBoolean("complete") || rows == null || rows.length() == 0) {
                if (kctPortalStatus != null) kctPortalStatus.setText(response.optBoolean("tableMatched")
                        && rows != null && rows.length() == 0
                        ? "KCT has no complete internal marks to import yet. Saved results were kept."
                        : "KCT marks are still loading or unreadable. Saved results were kept.");
                return;
            }
            List<InternalMark> incoming = InternalMark.fromJson(rows);
            if (incoming.isEmpty()) {
                if (kctPortalStatus != null) kctPortalStatus.setText("Rollcall could not read the KCT marks. Saved results were kept.");
                return;
            }
            android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
            LinkedHashMap<String, InternalMark> merged = new LinkedHashMap<>();
            JSONArray saved = new JSONArray(prefs.getString(INTERNAL_MARKS_KEY, "[]"));
            for (InternalMark mark : InternalMark.fromJson(saved)) merged.put(mark.id, mark);
            boolean changed = false;
            for (InternalMark mark : incoming) {
                InternalMark previous = merged.put(mark.id, mark);
                if (!sameInternalMark(previous, mark)) changed = true;
            }
            while (merged.size() > 2000) {
                merged.remove(merged.keySet().iterator().next());
                changed = true;
            }
            if (!changed) {
                if (kctPortalStatus != null) kctPortalStatus.setText("KCT internal marks are up to date.");
                return;
            }
            JSONArray result = new JSONArray();
            long syncedAt = System.currentTimeMillis();
            for (InternalMark mark : merged.values()) {
                JSONObject row = new JSONObject();
                row.put("id", mark.id); row.put("semester", mark.semester); row.put("courseCode", mark.courseCode);
                row.put("course", mark.course); row.put("assessment", mark.assessment); row.put("status", mark.status);
                row.put("date", mark.date); row.put("publishedAt", mark.publishedAt); row.put("source", mark.source);
                row.put("lastSyncedAt", syncedAt);
                if (mark.scoreAvailable) { row.put("score", mark.score); row.put("maximum", mark.maximum); }
                result.put(row);
            }
            prefs.edit().putString(INTERNAL_MARKS_KEY, result.toString()).apply();
            CloudAccountClient.enqueueSnapshotSync(this);
            if (kctPortalStatus != null) kctPortalStatus.setText("Imported " + incoming.size() + " KCT internal marks.");
            if (dashboardView != null) render(LiveSnapshotStore.get());
        } catch (Exception ignored) {
            // Keep the last valid internal-mark snapshot when the portal markup is incomplete.
        }
    }

    private boolean sameInternalMark(InternalMark previous, InternalMark next) {
        return previous != null && previous.id.equals(next.id) && previous.semester.equals(next.semester)
                && previous.courseCode.equals(next.courseCode) && previous.course.equals(next.course)
                && previous.assessment.equals(next.assessment) && previous.status.equals(next.status)
                && previous.date.equals(next.date) && previous.publishedAt.equals(next.publishedAt)
                && previous.source.equals(next.source) && previous.scoreAvailable == next.scoreAvailable
                && (!next.scoreAvailable || (Double.compare(previous.score, next.score) == 0
                && Double.compare(previous.maximum, next.maximum) == 0));
    }

    private void readKctAcademicRecords(String encoded) {
        if (encoded == null || encoded.equals("null")) return;
        try {
            Object decoded = new org.json.JSONTokener(encoded).nextValue();
            if (decoded instanceof String) decoded = new org.json.JSONTokener((String) decoded).nextValue();
            JSONObject response = decoded instanceof JSONObject ? (JSONObject) decoded : new JSONObject();
            JSONArray incoming = response.optJSONArray("records");
            JSONArray examRows = response.optJSONArray("exams");
            android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
            boolean completeCourseList = response.optBoolean("complete", false)
                    && "Student_complete_course".equals(response.optString("source", ""))
                    && incoming != null && incoming.length() >= 2;
            boolean savedCompleteCourseList = false;
            int uniqueCourseRows = 0;
            int distinctCodes = 0;
            int distinctNames = 0;
            if (completeCourseList) {
                java.util.LinkedHashMap<String, JSONObject> clean = new java.util.LinkedHashMap<>();
                java.util.HashSet<String> codes = new java.util.HashSet<>();
                java.util.HashSet<String> names = new java.util.HashSet<>();
                for (int i = 0; i < incoming.length(); i++) {
                    JSONObject item = incoming.optJSONObject(i);
                    if (item == null) continue;
                    String semester = item.optString("semester", "").trim();
                    String code = item.optString("code", "").trim();
                    String name = item.optString("name", "").trim();
                    String grade = item.optString("grade", "").trim().toUpperCase(Locale.ROOT);
                    double credits = item.optDouble("credits", -1);
                    if (semester.isEmpty() || (code.isEmpty() && name.isEmpty()) || grade.isEmpty()
                            || Double.isNaN(credits) || Double.isInfinite(credits) || credits < 0 || credits > 30) continue;
                    JSONObject safe = new JSONObject();
                    safe.put("semester", semester.substring(0, Math.min(semester.length(), 160)));
                    safe.put("code", code.substring(0, Math.min(code.length(), 32)));
                    safe.put("name", name.substring(0, Math.min(name.length(), 120)));
                    safe.put("grade", grade);
                    safe.put("result", item.optString("result", "").substring(0,
                            Math.min(item.optString("result", "").length(), 24)));
                    safe.put("credits", credits);
                    if (!code.isEmpty()) codes.add(code.toLowerCase(Locale.ROOT));
                    if (!name.isEmpty()) names.add(name.toLowerCase(Locale.ROOT));
                    clean.put(academicRecordKey(safe), safe);
                }
                JSONArray records = new JSONArray();
                for (JSONObject item : clean.values()) records.put(item);
                uniqueCourseRows = records.length();
                distinctCodes = codes.size();
                distinctNames = names.size();
                // A collapsed or repeated portal card must never replace a fuller saved result set.
                if (records.length() >= 2 && records.length() == incoming.length()) {
                    prefs.edit().putString(ACADEMIC_RECORDS_KEY, records.toString())
                            .putLong(ACADEMIC_UPDATED_KEY, System.currentTimeMillis()).apply();
                    CloudAccountClient.enqueueSnapshotSync(this);
                    savedCompleteCourseList = true;
                }
            }
            boolean authenticated = response.optBoolean("authenticated", false);
            boolean examPage = response.optBoolean("examPage", false);
            if (examPage) prefs.edit().putBoolean("kct_portal_authenticated", true).apply();
            if (examPage && examRows != null && response.optBoolean("verified")) {
                saveUpcomingExam(prefs, examRows);
                CloudAccountClient.enqueueSnapshotSync(this);
                if (dashboardView != null) render(LiveSnapshotStore.get());
            }
            boolean timedOut = authenticated && kctSyncStartedAt > 0
                    && System.currentTimeMillis() - kctSyncStartedAt > 45_000L;
            if (examPage || timedOut) {
                kctSyncStartedAt = 0;
                if (kctPortalStatus != null) {
                    if (savedCompleteCourseList) kctPortalStatus.setText("KCT results and exam details are up to date on this device.");
                    else if (incoming != null && incoming.length() > 0 && uniqueCourseRows > 0)
                        kctPortalStatus.setText("KCT showed " + incoming.length() + " result rows, but only "
                                + uniqueCourseRows + " matched distinct courses (" + distinctCodes + " codes, "
                                + distinctNames + " names). Nothing was saved; reopen Completed Courses to retry.");
                    else kctPortalStatus.setText(examPage
                            ? "Exam schedule checked. The completed-course panel is still open to collect results."
                            : "KCT is open. Navigate to Academics or Exam Scheduler while Rollcall checks the portal.");
                }
            } else if (kctPortalStatus != null) {
                String panel = response.optString("coursePanel", "missing");
                kctPortalStatus.setText("missing".equals(panel)
                        ? "Open KCT Academics → Completed Courses to import semester results."
                        : savedCompleteCourseList
                        ? "Imported " + incoming.length() + " completed-course results. They are available in Marks & academics."
                        : uniqueCourseRows > 0 && incoming != null && uniqueCourseRows < incoming.length()
                        ? "KCT showed " + incoming.length() + " grade rows, but only " + uniqueCourseRows
                        + " distinct course matches (" + distinctCodes + " codes, " + distinctNames + " names). No results were saved."
                        : "visible".equals(panel) && response.optInt("expectedCount") > 0
                        ? "KCT results: read " + (incoming == null ? 0 : incoming.length()) + " of "
                        + response.optInt("expectedCount") + " grade entries. No partial GPA was saved."
                        : "KCT completed courses are not open yet; Rollcall is checking the portal tabs.");
            }
        } catch (Exception ignored) {
            // Keep the last valid on-device academic snapshot when the portal changes its markup.
        }
    }

    private void readKctExamCards(String encoded) {
        if (encoded == null || encoded.equals("null")) return;
        try {
            Object decoded = new org.json.JSONTokener(encoded).nextValue();
            if (decoded instanceof String) decoded = new org.json.JSONTokener((String) decoded).nextValue();
            if (!(decoded instanceof JSONObject)) return;
            JSONObject response = (JSONObject) decoded;
            JSONArray exams = response.optJSONArray("exams");
            if (!response.optBoolean("examPage") || exams == null || !response.optBoolean("verified")) return;
            android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
            saveUpcomingExam(prefs, exams);
            CloudAccountClient.enqueueSnapshotSync(this);
            if (dashboardView != null) render(LiveSnapshotStore.get());
            if (kctPortalStatus != null)
                kctPortalStatus.setText("Upcoming exam details are saved on this device.");
        } catch (Exception ignored) {
            // Keep the previous on-device exam if the portal changes its card markup.
        }
    }

    private void saveUpcomingExam(android.content.SharedPreferences prefs, JSONArray source) throws JSONException {
        long now = System.currentTimeMillis();
        java.util.Calendar today = java.util.Calendar.getInstance();
        today.set(java.util.Calendar.HOUR_OF_DAY, 0);
        today.set(java.util.Calendar.MINUTE, 0);
        today.set(java.util.Calendar.SECOND, 0);
        today.set(java.util.Calendar.MILLISECOND, 0);
        JSONObject upcoming = null;
        for (int i = 0; i < source.length(); i++) {
            JSONObject raw = source.optJSONObject(i);
            if (raw == null) continue;
            String title = raw.optString("title", "").trim();
            long startsAt = raw.optLong("startsAt", 0);
            boolean hasTime = raw.optBoolean("hasTime", false);
            if (title.isEmpty() || title.matches("(?i).*(roll number|register number|student id|email|mobile|address).*")
                    || startsAt <= 0 || (hasTime ? startsAt <= now : startsAt < today.getTimeInMillis())) continue;
            JSONObject item = new JSONObject();
            item.put("title", title.substring(0, Math.min(title.length(), 120)));
            String course = raw.optString("course", title).trim();
            item.put("course", course.substring(0, Math.min(course.length(), 120)));
            String type = raw.optString("type", "").trim();
            item.put("type", type.substring(0, Math.min(type.length(), 40)));
            item.put("session", raw.optString("session", "").trim().toUpperCase(Locale.ROOT));
            String code = raw.optString("code", "").trim();
            item.put("code", code.substring(0, Math.min(code.length(), 32)));
            String details = raw.optString("details", "").trim();
            item.put("details", details.substring(0, Math.min(details.length(), 180)));
            item.put("startsAt", startsAt);
            item.put("hasTime", hasTime);
            upcoming = item;
            break;
        }
        android.content.SharedPreferences.Editor edit = prefs.edit()
                .remove(UPCOMING_EXAMS_KEY).putLong(EXAM_SCHEDULE_CHECKED_KEY, now);
        if (upcoming == null) edit.remove(UPCOMING_EXAM_KEY);
        else edit.putString(UPCOMING_EXAM_KEY, upcoming.toString());
        edit.apply();
    }

    private String academicRecordKey(JSONObject item) {
        return item.optString("semester", "").toLowerCase(Locale.ROOT) + "|"
                + item.optString("code", "").toLowerCase(Locale.ROOT) + "|"
                + item.optString("name", "").toLowerCase(Locale.ROOT);
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(palette.themeIndex == AppPalette.VEYL ? label.replace("  ↗", "") : label);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTypeface(boldAppTypeface());
        button.setTextColor(BUTTON_TEXT);
        button.setBackground(background(BUTTON, 0, 10));
        return button;
    }

    private LinearLayout.LayoutParams topMargin(int width, int height, int marginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.topMargin = dp(marginDp);
        return params;
    }

    private LinearLayout cardContainer() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(RollcallSpacing.SPACE_5), dp(RollcallSpacing.SPACE_5),
                dp(RollcallSpacing.SPACE_5), dp(RollcallSpacing.SPACE_5));
        card.setBackground(background(SURFACE, BORDER, palette.cardRadius));
        return card;
    }

    private TextView text(String value, float size, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,
                palette.themeIndex == AppPalette.VEYL && size >= 28 ? Math.min(size, 30) : size);
        view.setTextColor(color);
        view.setTypeface(style == Typeface.BOLD ? boldAppTypeface() : appTypeface());
        view.setFontFeatureSettings("tnum");
        view.setIncludeFontPadding(false);
        return view;
    }

    private Typeface boldAppTypeface() {
        if (appBoldTypeface == null) appBoldTypeface = themeTypography.bodyBold;
        return appBoldTypeface;
    }

    private Typeface appTypeface() {
        if (appTypeface == null) appTypeface = themeTypography.body;
        return appTypeface;
    }

    private void render(LiveSnapshotStore.Snapshot snapshot) {
        // WorkManager can publish a snapshot off the UI thread. All rendering and
        // view mutations must be serialized on the activity's main thread.
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            handler.post(() -> render(LiveSnapshotStore.get()));
            return;
        }
        if (!selectedSemesterKey.isEmpty()) {
            LiveSnapshotStore.Snapshot selected = SemesterSnapshotStore.snapshot(this, selectedSemesterKey);
            if (selected != null) snapshot = selected;
            else selectedSemesterKey = "";
        }
        List<Attendance> rows = new ArrayList<>(snapshot.attendance);
        Collections.sort(rows, (a, b) -> {
            int empty = Boolean.compare(a.countsKnown && a.total == 0, b.countsKnown && b.total == 0);
            if (empty != 0) return empty;
            int percent = Double.compare(a.percentage(), b.percentage());
            return percent != 0 ? percent : a.code.compareTo(b.code);
        });
        int under = 0;
        int onTrack = 0, knownAttended = 0, knownTotal = 0;
        for (Attendance row : rows) {
            if (isBelowTarget(row)) under++;
            if (row.countsKnown && row.total > 0) {
                knownAttended += row.attended;
                knownTotal += row.total;
                if (!isBelowTarget(row)) onTrack++;
            }
        }
        DashboardView.State ui = new DashboardView.State();
        ui.semesterKeys = SemesterSnapshotStore.keys(this);
        for (String key : ui.semesterKeys) ui.semesterLabels.add(SemesterSnapshotStore.label(this, key));
        ui.selectedSemesterKey = selectedSemesterKey.isEmpty()
                ? SemesterSnapshotStore.currentKey(this) : selectedSemesterKey;
        ui.historicalSemester = !selectedSemesterKey.isEmpty();
        ui.dark = darkTheme;
        ui.remindersEnabled = classRemindersEnabled;
        String appName = displayName.isEmpty() ? studentName : displayName;
        ui.name = appName.isEmpty() ? "MyCamu student" : appName;
        String[] nameParts = appName.trim().split("\\s+");
        ui.initials = nameParts.length == 0 || nameParts[0].isEmpty() ? "R"
                : nameParts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        if (nameParts.length > 1 && !nameParts[nameParts.length - 1].isEmpty())
            ui.initials += nameParts[nameParts.length - 1].substring(0, 1).toUpperCase(Locale.ROOT);
        ui.target = (int) Math.round(attendanceTarget);
        ui.attendanceLoaded = snapshot.attendanceAt > 0;
        ui.attendanceUpdatedAt = snapshot.attendanceAt;
        FirebaseUser signalUser = currentCloudUser();
        ui.cloudConfigured = signalUser != null && signalUser.isEmailVerified();
        ui.localOnly = BuildConfig.MYCAMU_ONLY;
        String myCamuIdentity = getSharedPreferences("mycamu_sync", MODE_PRIVATE).getString("account_context", "");
        ui.planOwnerKey = BuildConfig.MYCAMU_ONLY
                ? LeaveAtlasStore.localOwnerKey(myCamuIdentity)
                : LeaveAtlasStore.ownerKey(ui.cloudConfigured ? signalUser.getUid() : "", myCamuIdentity);
        ui.announcementsLoading = announcementsLoading;
        ui.announcementsLoaded = !announcementsLoading && announcementsError.isEmpty();
        ui.announcementsError = announcementsError;
        ui.announcements = new ArrayList<>(rollcallAnnouncements);
        ui.overallPercent = knownTotal == 0 ? -1 : (int) Math.round(100.0 * knownAttended / knownTotal);
        ui.heroMessage = knownTotal == 0 ? "— / —" : knownAttended + " / " + knownTotal;
        ui.overallCaption = "classes attended";
        ui.targetHint = knownTotal == 0 ? "Sync MyCamu to see your attendance"
                : ui.overallPercent < attendanceTarget
                ? Math.round(attendanceTarget - ui.overallPercent) + " pts below your " + ui.target + "% goal"
                : (ui.overallPercent - ui.target) + " pts above your " + ui.target + "% goal";
        ui.courses = rows.size();
        ui.below = under;
        ui.onTrack = onTrack;
        ui.query = searchQuery;
        ui.courseFilter = courseFilter;
        Map<String, String> courseCodeIndex = courseCodeIndex(rows);
        Map<String, ArrayList<LiveSnapshotStore.ClassMark>> marksByCourse = new HashMap<>();
        for (LiveSnapshotStore.ClassMark mark : snapshot.classMarks) {
            String code = courseCodeForSlot(mark.code, mark.name, courseCodeIndex);
            if (!code.isEmpty()) marksByCourse.computeIfAbsent(normalizeCourseCode(code), k -> new ArrayList<>()).add(mark);
        }
        Set<String> currentSemesterClassKeys = currentSemesterClassKeys(rows, marksByCourse, snapshot.timetable, courseCodeIndex);
        ui.currentSemesterClassKeys = currentSemesterClassKeys;
        Set<String> currentSemesterOdClasses = new HashSet<>();
        Set<String> approvedOdClasses = new HashSet<>();
        for (LiveSnapshotStore.LeaveRecord leave : snapshot.leaves) {
            if (!Attendance.isApprovedOd(leave.type, leave.status)) continue;
            JSONArray details;
            try { details = new JSONArray(leave.periodDetails); }
            catch (JSONException ignored) { continue; }
            for (int i = 0; i < details.length(); i++) {
                JSONObject slot = details.optJSONObject(i);
                if (slot == null) continue;
                long startsAt = slot.optLong("startsAt", 0);
                String code = courseCodeForSlot(slot.optString("code", ""), slot.optString("name", ""), courseCodeIndex);
                if (startsAt > 0 && !code.isEmpty()) {
                    String key = odClassKey(code, startsAt);
                    approvedOdClasses.add(key);
                    currentSemesterOdClasses.add(key);
                }
            }
        }
        for (LiveSnapshotStore.ClassMark mark : snapshot.classMarks) {
            String code = courseCodeForSlot(mark.code, mark.name, courseCodeIndex);
            String key = odClassKey(code, mark.startsAt);
            if (Attendance.isApprovedOd(mark.leaveType, mark.leaveStatus) && mark.startsAt > 0 && !code.isEmpty()) {
                approvedOdClasses.add(key);
            }
        }
        ui.approvedOdClasses = approvedOdClasses;
        ui.currentSemesterOdClasses = currentSemesterOdClasses;
        List<DashboardView.Course> courseRows = new ArrayList<>();
        for (Attendance row : rows) {
            DashboardView.Course item = new DashboardView.Course();
            item.code = row.code;
            item.name = row.name;
            item.percent = (float) row.percentage();
            item.attended = row.attended;
            item.total = row.total;
            item.countsKnown = row.countsKnown;
            int logged = 0, present = 0, approvedAbsent = 0;
            Set<String> courseOdClasses = new HashSet<>();
            Set<String> approvedAbsentKeys = new HashSet<>();
            for (String key : currentSemesterOdClasses)
                if (key.startsWith(normalizeCourseCode(row.code) + ":"))
                    courseOdClasses.add(key);
            boolean completeMarks = true;
            List<LiveSnapshotStore.ClassMark> courseMarks = marksByCourse.get(normalizeCourseCode(row.code));
            if (courseMarks == null) courseMarks = Collections.emptyList();
            for (LiveSnapshotStore.ClassMark mark : courseMarks) {
                String markCode = row.code;
                String key = odClassKey(markCode, mark.startsAt);
                if (!currentSemesterClassKeys.contains(key)) continue;
                logged++;
                if ("present".equals(mark.status)) present++;
                else if (!"absent".equals(mark.status)) completeMarks = false;
                if (mark.startsAt > 0) {
                    if ("absent".equals(mark.status) && courseOdClasses.contains(key)
                            && approvedAbsentKeys.add(key)) approvedAbsent++;
                }
            }
            item.odCount = courseOdClasses.size();
            item.odCredit = courseOdClasses.size();
            item.odReconciled = row.countsKnown && item.odCredit <= 1_000_000 - row.total;
            item.percentLabel = String.format(Locale.getDefault(), "%.0f%%", row.percentage());
            item.status = row.countsKnown && row.total == 0 ? "No classes yet"
                    : isBelowTarget(row) ? "Below target"
                    : row.percentage() == attendanceTarget ? "At target" : "Above target";
            item.counts = row.countsKnown ? row.attended + " attended / " + row.total + " total"
                    : "Attendance counts unavailable";
            item.guidance = row.guidance(attendanceTarget);
            if (row.countsKnown && row.total > 0) {
                if (row.percentage() < attendanceTarget) {
                    int needed = row.periodsToRecover(attendanceTarget);
                    item.targetCount = needed == Integer.MAX_VALUE ? "Target unreachable"
                            : "Attend " + needed + (needed == 1 ? " class" : " classes");
                } else {
                    int safeAbsences = row.safeAbsences(attendanceTarget);
                    item.targetCount = safeAbsences == 0 ? "Attend next class" : "Can miss " + safeAbsences;
                }
            }
            item.color = courseColor(row);
            item.below = isBelowTarget(row);
            item.expanded = expandedCourses.contains(row.code);
            courseRows.add(item);
        }
        Set<String> knownCourses = new HashSet<>();
        for (DashboardView.Course item : courseRows) knownCourses.add(normalizeCourseCode(item.code));
        for (LiveSnapshotStore.ClassSession session : snapshot.timetable) {
            if (session.allDay || session.cancelled) continue;
            String code = courseCodeForSlot(session.code, session.name, courseCodeIndex).trim();
            String name = session.name == null ? "" : session.name.trim();
            if (code.isEmpty() && name.isEmpty()) continue;
            String identity = normalizeCourseCode(code.isEmpty() ? name : code);
            if (!knownCourses.add(identity)) continue;
            DashboardView.Course item = new DashboardView.Course();
            item.code = code.isEmpty() ? name : code;
            item.name = name.isEmpty() ? code : name;
            item.percentLabel = "—";
            item.counts = "Attendance counts unavailable";
            item.status = "Attendance pending";
            item.guidance = "Attendance appears after MyCamu records the first class.";
            item.expanded = expandedCourses.contains(item.code);
            courseRows.add(item);
        }
        ui.courses = courseRows.size();
        ui.rows = courseRows;
        ui.timetableLoaded = snapshot.timetableAt > 0;
        ui.timetableCoverageKnown = snapshot.timetableCoverageKnown;
        ui.leavesLoaded = snapshot.leavesAt > 0;
        loadAcademicRecords(ui);
        ui.timetableUpdatedAt = snapshot.timetableAt;
        ui.classMarksUpdatedAt = snapshot.classMarksAt;
        ui.latestClassName = latestClassAttendanceId.isEmpty() ? "" : latestClassAttendanceName;
        ui.latestClassStatus = latestClassAttendanceId.isEmpty() ? "" : latestClassAttendanceStatus;
        if (ui.latestClassName.isEmpty()) {
            LiveSnapshotStore.ClassMark latestMark = null;
            long now = System.currentTimeMillis();
            for (LiveSnapshotStore.ClassMark mark : snapshot.classMarks) {
                if (mark.startsAt <= now && (latestMark == null || mark.startsAt > latestMark.startsAt)) latestMark = mark;
            }
            if (latestMark != null) {
                ui.latestClassName = latestMark.name;
                ui.latestClassStatus = latestMark.status;
            }
        }
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE, d MMM", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
        for (LiveSnapshotStore.ClassSession session : snapshot.timetable) {
            DashboardView.ScheduleItem item = new DashboardView.ScheduleItem();
            item.id = session.id;
            item.date = dayFormat.format(new Date(session.startsAt));
            item.startsAt = session.startsAt;
            item.endsAt = session.endsAt;
            item.time = timeFormat.format(new Date(session.startsAt));
            if (session.endsAt > session.startsAt && !session.allDay)
                item.time += " – " + timeFormat.format(new Date(session.endsAt));
            item.name = session.name;
            item.code = session.code;
            item.allDay = session.allDay;
            item.cancelled = session.cancelled;
            if (!isPlaceholder(session.location)) item.details = session.location.trim();
            if (!isPlaceholder(session.staff)) item.details += (item.details.isEmpty() ? "" : "  ·  ") + session.staff.trim();
            ui.timetable.add(item);
        }
        SimpleDateFormat leaveDate = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
        for (LiveSnapshotStore.LeaveRecord leave : snapshot.leaves) {
            DashboardView.LeaveItem item = new DashboardView.LeaveItem();
            item.id = leave.id;
            item.type = leave.type.isEmpty() ? "Leave" : leave.type;
            item.status = leave.status;
            item.startsAt = leave.startsAt;
            item.endsAt = leave.endsAt;
            item.periods = leave.periods;
            item.periodNumbers = leave.periodNumbers;
            item.periodDetails = leave.periodDetails;
            item.currentSemester = leave.currentSemester;
            item.semesterKnown = leave.semesterKnown;
            item.date = leaveDate.format(new Date(leave.startsAt));
            if (leave.endsAt > leave.startsAt) item.date += " – " + leaveDate.format(new Date(leave.endsAt));
            item.details = leave.periods > 0 ? leave.periods + (leave.periods == 1 ? " period" : " periods") : "";
            String status = leave.status.toLowerCase(Locale.ROOT);
            item.color = status.contains("approv") ? GREEN : status.contains("reject") ? RED
                    : status.contains("submit") || status.contains("pending") ? AMBER : MUTED;
            ui.leaves.add(item);
        }
        SimpleDateFormat historyDay = new SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault());
        for (LiveSnapshotStore.ClassMark mark : snapshot.classMarks) {
            DashboardView.ClassMarkItem item = new DashboardView.ClassMarkItem();
            item.id = mark.id;
            item.name = mark.name.isEmpty() ? mark.code : mark.name;
            item.code = mark.code;
            item.day = historyDay.format(new Date(mark.startsAt));
            item.time = timeFormat.format(new Date(mark.startsAt));
            item.startsAt = mark.startsAt;
            item.status = mark.status;
            item.leaveType = mark.leaveType;
            item.leaveStatus = mark.leaveStatus;
            item.color = "present".equals(mark.status) ? GREEN : "absent".equals(mark.status) ? RED
                    : "not_taken".equals(mark.status) ? AMBER : MUTED;
            ui.classMarks.add(item);
        }
        ui.syncing = syncInProgress;
        ui.sessionExpired = sessionExpired;
        ui.syncError = !snapshot.syncError.isEmpty();
        ui.partialSync = snapshot.attendanceAt > 0 && snapshot.timetableAt > 0 && !snapshot.timetableCoverageKnown;
        ui.partialSyncStatus = ui.partialSync
                ? "MyCamu couldn't refresh your timetable. Your saved schedule may be out of date." : "";
        ui.syncSucceeded = snapshot.attendanceAt > 0 && snapshot.syncError.isEmpty() && !syncInProgress;
        ui.status = sessionExpired ? (snapshot.attendanceAt > 0
                    ? "Sign-in expired · saved attendance " + relativeAge(snapshot.attendanceAt)
                    : "MyCamu sign-in expired · tap refresh to reconnect")
                : syncInProgress ? "Syncing MyCamu…"
                : ui.syncError ? (snapshot.attendanceAt > 0
                    ? snapshot.syncError + " · saved attendance " + relativeAge(snapshot.attendanceAt)
                    : snapshot.timetableAt > 0 ? "Timetable saved · attendance check will retry"
                    : "Sync failed · tap refresh to retry")
                : snapshot.attendanceAt == 0 ? (snapshot.timetableAt > 0
                    ? "Timetable updated " + relativeAge(snapshot.timetableAt) + " · attendance pending"
                    : "Not synced · tap refresh to connect MyCamu")
                : snapshot.attendance.isEmpty() ? "No attendance registered yet · "
                    + (snapshot.timetableAt > 0 ? "timetable updated " + relativeAge(snapshot.timetableAt)
                    : "waiting for timetable")
                : ui.partialSync ? "Attendance updated " + relativeAge(snapshot.attendanceAt)
                    + " · timetable may be out of date"
                : "Attendance updated " + relativeAge(snapshot.attendanceAt);
        dashboardView.update(ui);
        RollcallTodayWidget.refresh(this);
    }

    private String relativeAge(long timestamp) {
        long minutes = Math.max(0, (System.currentTimeMillis() - timestamp) / 60_000L);
        if (minutes == 0) return "just now";
        if (minutes < 60) return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        long hours = minutes / 60;
        if (hours < 24) return hours + (hours == 1 ? " hour ago" : " hours ago");
        long days = hours / 24;
        return days + (days == 1 ? " day ago" : " days ago");
    }

    private void loadAcademicRecords(DashboardView.State ui) {
        if (BuildConfig.MYCAMU_ONLY) return;
        android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        ui.academicUpdatedAt = prefs.getLong(ACADEMIC_UPDATED_KEY, 0);
        ui.examScheduleCheckedAt = prefs.getLong(EXAM_SCHEDULE_CHECKED_KEY, 0);
        ui.academicConnected = prefs.getBoolean("kct_portal_authenticated", false);
        ui.academicStatus = prefs.getBoolean("kct_portal_session_expired", false)
                ? "KCT session ended. Sign in again; saved academic data stays on this phone."
                : ui.academicUpdatedAt > 0 ? "Saved on this device. KCT remains the source of truth." : "";
        try {
            JSONObject exam = new JSONObject(prefs.getString(UPCOMING_EXAM_KEY, "{}"));
            String savedTitle = exam.optString("title", "").trim();
            ui.upcomingExamTitle = exam.optString("course", savedTitle).trim();
            ui.upcomingExamType = exam.optString("type", "").trim();
            ui.upcomingExamSession = exam.optString("session", "").trim().toUpperCase(Locale.ROOT);
            ui.upcomingExamCode = exam.optString("code", "").trim();
            if (ui.upcomingExamType.isEmpty() && savedTitle.contains(":")) {
                int separator = savedTitle.indexOf(':');
                ui.upcomingExamType = savedTitle.substring(0, separator).trim();
                ui.upcomingExamTitle = savedTitle.substring(separator + 1).trim();
            }
            if (ui.upcomingExamSession.isEmpty()) {
                java.util.regex.Matcher session = java.util.regex.Pattern.compile("\\b(AN|FN)\\b", java.util.regex.Pattern.CASE_INSENSITIVE)
                        .matcher(exam.optString("details", ""));
                if (session.find()) ui.upcomingExamSession = session.group(1).toUpperCase(Locale.ROOT);
            }
            String savedDetails = exam.optString("details", "").trim();
            if (ui.upcomingExamCode.isEmpty()) {
                for (String part : savedDetails.split(" · ")) {
                    if (part.matches("(?i)(?=.*[a-z])(?=.*\\d)[a-z0-9/-]{4,24}")) {
                        ui.upcomingExamCode = part;
                        break;
                    }
                }
            }
            java.util.ArrayList<String> visibleDetails = new java.util.ArrayList<>();
            for (String part : savedDetails.split(" · "))
                if (!part.equalsIgnoreCase(ui.upcomingExamCode) && !part.matches("(?i)\\s*(AN|FN)\\s*"))
                    visibleDetails.add(part);
            ui.upcomingExamDetails = android.text.TextUtils.join(" · ", visibleDetails);
            ui.upcomingExamAt = exam.optLong("startsAt", 0);
            ui.upcomingExamHasTime = exam.optBoolean("hasTime", false);
        } catch (JSONException ignored) {
            ui.upcomingExamTitle = "";
            ui.upcomingExamType = "";
            ui.upcomingExamSession = "";
            ui.upcomingExamCode = "";
            ui.upcomingExamDetails = "";
            ui.upcomingExamAt = 0;
            ui.upcomingExamHasTime = false;
        }
        try {
            JSONArray records = new JSONArray(prefs.getString(ACADEMIC_RECORDS_KEY, "[]"));
            for (int i = 0; i < records.length(); i++) {
                JSONObject raw = records.optJSONObject(i);
                if (raw == null) continue;
                DashboardView.AcademicCourse course = new DashboardView.AcademicCourse();
                course.semester = raw.optString("semester", "").trim();
                course.code = raw.optString("code", "").trim();
                course.name = raw.optString("name", "").trim();
                course.grade = raw.optString("grade", "").trim().toUpperCase(Locale.ROOT);
                course.result = raw.optString("result", "").trim();
                course.credits = raw.optDouble("credits", -1);
                if (course.semester.isEmpty() || (course.code.isEmpty() && course.name.isEmpty())
                        || course.grade.isEmpty() || Double.isNaN(course.credits) || Double.isInfinite(course.credits)
                        || course.credits < 0 || course.credits > 30) continue;
                ui.academicCourses.add(course);
            }
        } catch (JSONException ignored) {
            ui.academicStatus = "Saved academic data could not be read. Open KCT to refresh it.";
        }
        try {
            ui.internalMarks.addAll(InternalMark.fromJson(new JSONArray(prefs.getString("kct_internal_marks", "[]"))));
        } catch (JSONException ignored) {
            ui.academicStatus = "Saved internal assessment data could not be read. Open KCT to refresh it.";
        }
    }

    private static String normalizeCourseCode(String code) {
        return code == null ? "" : code.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static Map<String, String> courseCodeIndex(List<Attendance> rows) {
        Map<String, String> index = new HashMap<>();
        for (Attendance row : rows) {
            index.put(normalizeCourseCode(row.code), row.code);
            index.putIfAbsent(normalizeCourseCode(row.name), row.code);
        }
        return index;
    }

    private static String courseCodeForSlot(String code, String name, Map<String, String> index) {
        String normalizedCode = normalizeCourseCode(code);
        String byCode = index.get(normalizedCode);
        if (byCode != null) return byCode;
        String byName = index.get(normalizeCourseCode(name));
        return byName == null ? (code == null ? "" : code) : byName;
    }

    private static Set<String> currentSemesterClassKeys(List<Attendance> courses,
            Map<String, ArrayList<LiveSnapshotStore.ClassMark>> marksByCourse,
            List<LiveSnapshotStore.ClassSession> timetable, Map<String, String> courseCodeIndex) {
        Set<String> keys = new HashSet<>();
        for (Attendance course : courses) {
            if (!course.countsKnown || course.total <= 0) continue;
            ArrayList<LiveSnapshotStore.ClassMark> source = marksByCourse.get(normalizeCourseCode(course.code));
            if (source == null) continue;
            ArrayList<LiveSnapshotStore.ClassMark> matching = new ArrayList<>();
            for (LiveSnapshotStore.ClassMark mark : source) {
                if (!"present".equals(mark.status) && !"absent".equals(mark.status)) continue;
                if (mark.startsAt > 0) matching.add(mark);
            }
            Collections.sort(matching, (a, b) -> Long.compare(b.startsAt, a.startsAt));
            for (int i = 0; i < Math.min(course.total, matching.size()); i++)
                keys.add(odClassKey(course.code, matching.get(i).startsAt));
        }
        for (LiveSnapshotStore.ClassSession session : timetable) {
            if (session.allDay || session.cancelled || session.startsAt <= 0) continue;
            String code = courseCodeForSlot(session.code, session.name, courseCodeIndex);
            for (Attendance course : courses)
                if (normalizeCourseCode(course.code).equals(normalizeCourseCode(code))) {
                    keys.add(odClassKey(course.code, session.startsAt));
                    break;
                }
        }
        return keys;
    }

    private static String odClassKey(String code, long startsAt) {
        return normalizeCourseCode(code) + ":" + (startsAt / 60_000L);
    }

    private static boolean isPlaceholder(String value) {
        return value == null || value.trim().isEmpty() || value.trim().matches("[-–—]+");
    }

    private int courseColor(Attendance row) {
        if (row.countsKnown && row.total == 0) return MUTED;
        if (row.percentage() < attendanceTarget) return RED;
        if (row.percentage() < Math.min(100, attendanceTarget + 10)) return AMBER;
        return GREEN;
    }

    private boolean isBelowTarget(Attendance row) {
        return !(row.countsKnown && row.total == 0) && row.percentage() < attendanceTarget;
    }

    private GradientDrawable background(int color, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        int themeRadius = radius >= 24 ? palette.featureRadius
                : radius >= 16 && radius <= 22 ? palette.cardRadius
                : radius >= 10 && radius <= 14 ? palette.controlRadius : radius;
        drawable.setCornerRadius(dp(themeRadius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private void showMyCamu() {
        showAppScreen(webPage);
        if (sessionExpired) {
            reconnectAttempted = false;
            if (webView != null) webView.loadUrl(HOME);
        }
        if (webStatus != null && sessionExpired)
            webStatus.setText("Your MyCamu sign-in has expired. Sign in below; your saved attendance stays on this device.");
        if (webSyncButton != null) webSyncButton.setText("Check sign-in");
        handler.removeCallbacks(routeMonitor);
        handler.post(routeMonitor);
    }

    private void showDashboard() {
        if (!connectedOnce) {
            showSyncMessage("Sign in to MyCamu to continue to your dashboard.");
            return;
        }
        showAppScreen(dashboard);
        render(LiveSnapshotStore.get());
    }

    private void syncAttendance() { syncAttendance(false); }

    private void syncAttendance(boolean forceAcademic) {
        if (webView == null || !isCamuPortal(webView.getUrl())) {
            syncErrorMessage = "MyCamu is still loading. Try Sync again in a moment.";
            showSyncMessage(syncErrorMessage);
            return;
        }
        if (syncInProgress) return;
        if (!getPreferences(MODE_PRIVATE).getBoolean(MYCAMU_CONSENT_KEY, false)) {
            webView.evaluateJavascript(CAMU_SIGNED_IN, value -> {
                if ("true".equals(value)) {
                    initialSyncAttempted = true;
                    showMyCamuConsent();
                } else {
                    initialSyncAttempted = false;
                    showSyncMessage("Sign in to MyCamu first. Rollcall will ask you to review access after sign-in.");
                }
            });
            return;
        }
        if (!connectedOnce) initialSyncAttempted = true;
        if (connectedOnce && sessionExpired) {
            sessionExpired = false;
            reconnectInProgress = true;
        }
        syncErrorMessage = "";
        syncInProgress = true;
        long now = System.currentTimeMillis();
        lastAutoSyncAt = now;
        boolean includeAcademic = forceAcademic || !hasClassAttendanceSync || now - lastAcademicSyncAttemptAt >= ACADEMIC_SYNC_INTERVAL_MS;
        if (includeAcademic) {
            lastAcademicSyncAttemptAt = now;
            getPreferences(MODE_PRIVATE).edit().putLong("last_academic_sync_attempt", now).apply();
        }
        boolean includeHistory = forceAcademic || now - lastClassLogSyncAt >= CLASS_LOG_SYNC_INTERVAL_MS;
        if (includeHistory) {
            lastClassLogSyncAt = now;
            getPreferences(MODE_PRIVATE).edit().putLong("last_class_log_sync_attempt", now).apply();
        }
        pollCount = 0;
        showSyncMessage("Requesting attendance from MyCamu…");
        if (webSyncButton != null) {
            webSyncButton.setText("Refreshing…");
            webSyncButton.setEnabled(false);
        }
        handler.removeCallbacks(syncTimeout);
        handler.postDelayed(syncTimeout, SYNC_TIMEOUT_MS);
        webView.evaluateJavascript(START_SYNC.replace("__INCLUDE_ACADEMIC__", String.valueOf(includeAcademic))
                        .replace("__INCLUDE_HISTORY__", String.valueOf(includeHistory)),
                value -> handler.postDelayed(pollResult, RESULT_POLL_INTERVAL_MS));
    }

    private void checkMyCamuSession() {
        sessionCheckInProgress = true;
        webView.evaluateJavascript(CAMU_SIGNED_IN, value -> {
            sessionCheckInProgress = false;
            if (isFinishing() || webView == null || !isCamuPortal(webView.getUrl()) || syncInProgress) return;
            boolean signedIn = "true".equals(value);
            if (!connectedOnce) {
                if (signedIn && !initialSyncAttempted) {
                    initialSyncAttempted = true;
                    if (getPreferences(MODE_PRIVATE).getBoolean(MYCAMU_CONSENT_KEY, false)) syncAttendance(true);
                    else showMyCamuConsent();
                }
                return;
            }
            if (!signedIn) {
                lastProgramAvailable = false;
                if (!sessionExpired) {
                    sessionExpired = true;
                    syncErrorMessage = "MyCamu sign-in expired. Tap the refresh control to reconnect.";
                    LiveSnapshotStore.syncError(MainActivity.this, syncErrorMessage);
                    if (webStatus != null) webStatus.setText("Your MyCamu sign-in has expired. Sign in below; your saved attendance stays on this device.");
                    render(LiveSnapshotStore.get());
                }
                return;
            }
            if (!lastProgramAvailable) {
                lastProgramAvailable = true;
                reconnectAttempted = false;
            }
            if (sessionExpired) {
                if (webPage == null || webPage.getVisibility() != View.VISIBLE || reconnectAttempted) return;
                if (!getPreferences(MODE_PRIVATE).getBoolean(MYCAMU_CONSENT_KEY, false)) {
                    reconnectAttempted = true;
                    showMyCamuConsent();
                    return;
                }
                reconnectAttempted = true;
                sessionExpired = false;
                reconnectInProgress = true;
                syncErrorMessage = "";
                if (webStatus != null) webStatus.setText("MyCamu sign-in confirmed. Refreshing attendance…");
                syncAttendance(true);
            } else if (forceForegroundSync || System.currentTimeMillis() - lastAutoSyncAt >= AUTO_SYNC_INTERVAL_MS) {
                forceForegroundSync = false;
                syncAttendance(true);
            }
        });
    }

    private void readResult(String value) {
        if (!syncInProgress) return;
        try {
            JSONObject result = new JSONObject(value);
            String state = result.optString("state", "pending");
            if ("pending".equals(state) || "loading".equals(state)) {
                handler.postDelayed(pollResult, RESULT_POLL_INTERVAL_MS);
                return;
            }
            if ("profile".equals(state) || "auth".equals(state)) {
                if (connectedOnce) {
                    sessionExpired = true;
                    reconnectInProgress = false;
                    finishSync("MyCamu sign-in is needed. Sign in again to refresh attendance.");
                } else finishSync("Sign in to MyCamu, then tap Check sign-in to continue.");
                return;
            }
            if (!"ready".equals(state)) {
                String reason = result.optString("reason", "unexpected response");
                finishSync("MyCamu could not refresh attendance (" + reason + "). Tap Sync to retry.");
                return;
            }
            JSONArray source = result.optJSONArray("rows");
            if (source == null) {
                finishSync("MyCamu did not return a course list. Check your sign-in and try again.");
                return;
            }
            saveProfile(result.optJSONObject("profile"));
            JSONObject accountContext = result.optJSONObject("accountContext");
            String previousContext = getSharedPreferences("mycamu_sync", MODE_PRIVATE)
                    .getString("account_context", "");
            if (accountContext != null) {
                SemesterSnapshotStore.switchCurrent(this, accountContext, previousContext,
                        result.optString("semesterLabel", ""));
                selectedSemesterKey = "";
                getSharedPreferences("mycamu_sync", MODE_PRIVATE).edit()
                        .putString("account_context", accountContext.toString()).apply();
            }
            processClassAttendance(result.optJSONArray("classAttendance"));
            List<Attendance> rows = new ArrayList<>();
            for (int i = 0; i < source.length(); i++) {
                JSONObject row = source.optJSONObject(i);
                if (row == null) continue;
                try {
                    rows.add(new Attendance(row.optString("code"), row.optString("name"),
                            row.optInt("attended", -1), row.optInt("total", -1)));
                } catch (IllegalArgumentException ignored) { }
            }
            JSONObject timetableResult = result.optJSONObject("timetable");
            boolean timetableUpdated = timetableResult != null && "ready".equals(timetableResult.optString("state"));
            if (timetableUpdated) {
                List<LiveSnapshotStore.ClassSession> timetableRows = parseTimetable(timetableResult.optJSONArray("rows"));
                if (timetableResult.optBoolean("fullSemester", false)) {
                    AttendanceEventNotifier.timetableBaseline(this, timetableRows);
                    LiveSnapshotStore.timetable(this, timetableRows, timetableResult.optBoolean("coverageKnown", false));
                } else {
                    long[] window = LiveSnapshotStore.timetableWindow(System.currentTimeMillis());
                    LiveSnapshotStore.timetableWindow(this, timetableRows, window[0], window[1],
                            timetableResult.optBoolean("coverageKnown", false));
                }
                ClassReminderScheduler.schedule(this, LiveSnapshotStore.get().timetable);
            } else if (timetableResult != null && "error".equals(timetableResult.optString("state"))) {
                LiveSnapshotStore.timetableUnavailable(this);
            }
            JSONObject leaveResult = result.optJSONObject("leaves");
            boolean leavesUpdated = leaveResult != null && "ready".equals(leaveResult.optString("state"));
            if (leavesUpdated) LiveSnapshotStore.leaves(this, parseLeaves(leaveResult.optJSONArray("rows")));
            if (result.has("history")) LiveSnapshotStore.classMarks(this,
                    parseClassMarks(result.optJSONArray("history"), result.optJSONArray("classAttendance"), LiveSnapshotStore.get().timetable));
            boolean firstConnection = !connectedOnce;
            connectedOnce = true;
            lastProgramAvailable = true;
            sessionExpired = false;
            getPreferences(MODE_PRIVATE).edit().putBoolean(CONNECTED_KEY, true).apply();
            scheduleBackgroundSync();
            CloudAccountClient.enqueueSnapshotSync(this);
            if (webSyncButton != null) webSyncButton.setText("Sync attendance");
            if (dashboardWebButton != null) dashboardWebButton.setVisibility(View.VISIBLE);
            boolean attendanceError = result.optBoolean("attendanceError", false);
            if (!attendanceError) LiveSnapshotStore.attendance(this, rows);
            SemesterSnapshotStore.saveCurrent(this);
            String message = attendanceError ? "MyCamu timetable synced. Attendance could not be checked yet."
                    : rows.isEmpty() ? "MyCamu connected. No attendance is registered for this semester yet."
                    : "Synced " + rows.size() + " courses. Dashboard updated.";
            boolean timetableUnavailable = timetableResult != null
                    && "error".equals(timetableResult.optString("state"));
            boolean leaveUnavailable = leaveResult != null && "error".equals(leaveResult.optString("state"));
            if (timetableUnavailable) message += " MyCamu couldn't refresh your timetable ("
                    + timetableResult.optString("reason", "unknown error") + "). Your saved schedule was kept and may be out of date.";
            if (leaveUnavailable) message += " Leave and OD details couldn't be refreshed.";
            finishSync(message);
            if (firstConnection) {
                applyTheme();
                ViewGroup parent = (ViewGroup) dashboard.getParent();
                int index = parent.indexOfChild(dashboard);
                parent.removeView(dashboard);
                dashboard = buildDashboardView();
                dashboard.setVisibility(View.GONE);
                parent.addView(dashboard, index, new FrameLayout.LayoutParams(-1, -1));
                if (aboutPage != null) {
                    int aboutIndex = parent.indexOfChild(aboutPage);
                    parent.removeView(aboutPage);
                    aboutPage = buildAboutPage();
                    aboutPage.setVisibility(View.GONE);
                    parent.addView(aboutPage, aboutIndex, new FrameLayout.LayoutParams(-1, -1));
                }
            }
            if (firstConnection || reconnectInProgress) {
                reconnectInProgress = false;
                showDashboard();
            }
        } catch (JSONException | RuntimeException e) {
            finishSync("Could not read the attendance response. Tap Sync to try again.");
        }
    }

    private void processClassAttendance(JSONArray marks) {
        if (marks == null) return;
        hasClassAttendanceSync = true;
        JSONObject latest = null;
        long now = System.currentTimeMillis();
        android.content.SharedPreferences sent = getSharedPreferences("attendance_notice_state", MODE_PRIVATE);
        for (int i = 0; i < marks.length(); i++) {
            JSONObject mark = marks.optJSONObject(i);
            if (mark == null) continue;
            long end = mark.optLong("endsAt", 0), start = mark.optLong("startsAt", 0);
            if (start <= 0) continue;
            if (end <= now && (latest == null || start > latest.optLong("startsAt", 0))) latest = mark;
            String id = mark.optString("id", "");
            String status = mark.optString("status", "not_taken");
            String key = "attendance_notice_" + Integer.toHexString(id.hashCode());
            String previous = sent.getString(key, "");
            boolean confirmedStatus = "present".equals(status) || "absent".equals(status);
            boolean confirmedMissing = end <= now && "not_taken".equals(status)
                    && end <= now - ClassAttendanceNotifier.MISSING_MARK_GRACE_MS;
            if (end >= now - 90 * 60_000L && (confirmedStatus || confirmedMissing) && !status.equals(previous)) {
                if (ClassAttendanceNotifier.post(this, id, mark.optString("name", "Class"), status))
                    sent.edit().putString(key, status).apply();
            }
        }
        if (latest != null) {
            latestClassAttendanceId = latest.optString("id", "");
            latestClassAttendanceName = latest.optString("name", "Class");
            latestClassAttendanceStatus = latest.optString("status", "not_taken");
        }
    }

    private List<LiveSnapshotStore.ClassSession> parseTimetable(JSONArray source) {
        List<LiveSnapshotStore.ClassSession> rows = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (source == null) return rows;
        for (int i = 0; i < Math.min(source.length(), 2000); i++) {
            JSONObject row = source.optJSONObject(i);
            if (row == null) continue;
            long startsAt = row.optLong("startsAt", 0), endsAt = row.optLong("endsAt", startsAt);
            String id = row.optString("id", "");
            String code = row.optString("code", "");
            String name = row.optString("name", "");
            if (startsAt <= 0 || name.trim().isEmpty()) continue;
            if (id.isEmpty()) id = code + "_" + startsAt;
            String key = id + "_" + startsAt;
            if (!seen.add(key)) continue;
            rows.add(new LiveSnapshotStore.ClassSession(id, code, name,
                    row.optString("staff", ""), row.optString("location", ""), row.optString("kind", "class"),
                    startsAt, endsAt, row.optBoolean("allDay"), row.optBoolean("cancelled")));
        }
        Collections.sort(rows, (a, b) -> Long.compare(a.startsAt, b.startsAt));
        return rows;
    }

    private List<LiveSnapshotStore.LeaveRecord> parseLeaves(JSONArray source) {
        List<LiveSnapshotStore.LeaveRecord> rows = new ArrayList<>();
        if (source == null) return rows;
        for (int i = 0; i < Math.min(source.length(), 500); i++) {
            JSONObject row = source.optJSONObject(i);
            if (row == null) continue;
            long startsAt = row.optLong("startsAt", 0), endsAt = row.optLong("endsAt", startsAt);
            if (startsAt <= 0) continue;
            rows.add(new LiveSnapshotStore.LeaveRecord(row.optString("id", ""), row.optString("type", "Leave"),
                    row.optString("status", "Unknown"), startsAt, endsAt, row.optInt("periods", 0),
                    row.optString("periodNumbers", ""), row.optString("periodDetails", "[]"), row.optBoolean("currentSemester"), row.optBoolean("semesterKnown")));
        }
        Collections.sort(rows, (a, b) -> Long.compare(a.startsAt, b.startsAt));
        return rows;
    }

    private List<LiveSnapshotStore.ClassMark> parseClassMarks(JSONArray history, JSONArray recent,
                                                               List<LiveSnapshotStore.ClassSession> timetable) {
        Map<String, LiveSnapshotStore.ClassMark> marks = new java.util.LinkedHashMap<>();
        if (history != null) for (int i = 0; i < Math.min(history.length(), 2000); i++) {
            JSONObject row = history.optJSONObject(i);
            if (row == null) continue;
            long startsAt = row.optLong("startsAt", 0);
            if (startsAt <= 0) continue;
            String id = row.optString("id", "");
            String code = row.optString("code", "");
            LiveSnapshotStore.ClassSession session = ProviderClassMarkMatcher.match(
                    code, startsAt, timetable);
            if (session != null) {
                id = session.id;
                code = session.code;
            }
            if (id.isEmpty()) id = code + "_" + startsAt;
            marks.put(id, new LiveSnapshotStore.ClassMark(id, code, row.optString("name", code),
                    startsAt, row.optString("status", "unable_to_confirm"),
                    row.optString("leaveType"), row.optString("leaveStatus"), true));
        }
        if (recent != null) for (int i = 0; i < recent.length(); i++) {
            JSONObject row = recent.optJSONObject(i);
            if (row == null) continue;
            String id = row.optString("id", "");
            if (id.isEmpty()) continue;
            LiveSnapshotStore.ClassMark prior = marks.get(id);
            String status = row.optString("status", "unable_to_confirm");
            if (prior == null || !"unable_to_confirm".equals(status))
                marks.put(id, new LiveSnapshotStore.ClassMark(id, row.optString("code", ""),
                        row.optString("name", "Class"), row.optLong("startsAt", 0), status,
                        prior == null ? "" : prior.leaveType, prior == null ? "" : prior.leaveStatus,
                        prior != null && prior.leaveDetailsKnown));
        }
        List<LiveSnapshotStore.ClassMark> result = new ArrayList<>(marks.values());
        Collections.sort(result, (a, b) -> Long.compare(b.startsAt, a.startsAt));
        if (result.size() > 2000) return new ArrayList<>(result.subList(0, 2000));
        return result;
    }

    private void scheduleBackgroundSync() {
        if (!getPreferences(MODE_PRIVATE).getBoolean(MYCAMU_CONSENT_KEY, false)) return;
        if (getSharedPreferences("mycamu_sync", MODE_PRIVATE).getString("account_context", "").isEmpty()) return;
        Constraints constraints = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(AttendanceSyncWorker.class,
                15, java.util.concurrent.TimeUnit.MINUTES).setConstraints(constraints).build();
        WorkManager.getInstance(getApplicationContext()).enqueueUniquePeriodicWork(
                "mycamu-attendance-sync", ExistingPeriodicWorkPolicy.UPDATE, request);
    }

    private void finishSync(String message) {
        syncInProgress = false;
        lastAutoSyncAt = System.currentTimeMillis();
        boolean success = message.startsWith("Synced ") || message.startsWith("MyCamu connected.")
                || message.startsWith("MyCamu timetable synced.");
        syncErrorMessage = success ? "" : message;
        LiveSnapshotStore.syncError(this, syncErrorMessage);
        handler.removeCallbacks(syncTimeout);
        handler.removeCallbacks(pollResult);
        if (webSyncButton != null) {
            webSyncButton.setText(sessionExpired || !connectedOnce ? "Check sign-in" : "Sync attendance");
            webSyncButton.setEnabled(true);
        }
        showSyncMessage(message);
    }

    private void showSyncMessage(String message) {
        if (webStatus != null) webStatus.setText(message);
        dashboardMessage = message;
        if (!syncInProgress && !syncErrorMessage.isEmpty()) LiveSnapshotStore.syncError(this, syncErrorMessage);
        if (dashboardView != null) render(LiveSnapshotStore.get());
    }

    private static boolean isCamuPortal(String url) {
        if (url == null) return false;
        android.net.Uri uri = android.net.Uri.parse(url);
        if (!"https".equalsIgnoreCase(uri.getScheme())) return false;
        String host = uri.getHost();
        if (host == null) return false;
        host = host.toLowerCase(Locale.ROOT);
        for (String domain : new String[]{"mycamu.co.in", "mycamu.com", "camu.in", "camuerp.com", "camuerp.in"})
            if (host.equals(domain) || host.endsWith("." + domain)) return true;
        return false;
    }

    private void refreshAnnouncements() {
        FirebaseUser user = currentCloudUser();
        if (user == null || !user.isEmailVerified()) {
            rollcallAnnouncements.clear();
            announcementsLoading = false;
            announcementsError = "";
            if (dashboardView != null) render(LiveSnapshotStore.get());
            return;
        }
        if (announcementRequestInFlight) return;
        announcementRequestInFlight = true;
        announcementsLoading = true;
        announcementsError = "";
        if (dashboardView != null) render(LiveSnapshotStore.get());
        user.getIdToken(false).addOnCompleteListener(this, tokenTask -> {
            if (!tokenTask.isSuccessful() || tokenTask.getResult() == null) {
                completeAnnouncementRefresh(user.getUid(), null, "Sign in again to view updates.");
                return;
            }
            String token = tokenTask.getResult().getToken();
            new Thread(() -> {
                try {
                    List<DashboardView.Announcement> items = CloudAccountClient.parseAnnouncements(
                            CloudAccountClient.fetchAnnouncements(token));
                    handler.post(() -> completeAnnouncementRefresh(user.getUid(), items, ""));
                } catch (Exception error) {
                    handler.post(() -> completeAnnouncementRefresh(user.getUid(), null, error.getMessage()));
                }
            }, "rollcall-announcement-sync").start();
        });
    }

    private void completeAnnouncementRefresh(String expectedUid, List<DashboardView.Announcement> items, String error) {
        announcementRequestInFlight = false;
        FirebaseUser current = currentCloudUser();
        if (current == null || !current.getUid().equals(expectedUid)) return;
        rollcallAnnouncements.clear();
        if (items != null) rollcallAnnouncements.addAll(items);
        announcementsLoading = false;
        announcementsError = items == null ? (error == null ? "Unable to refresh updates." : error) : "";
        if (dashboardView != null) render(LiveSnapshotStore.get());
        if (items != null) scheduleAnnouncementPopup();
    }

    private void scheduleAnnouncementPopup() {
        handler.removeCallbacks(announcementPopupCheck);
        handler.postDelayed(announcementPopupCheck, 450L);
    }

    private void showNewAnnouncementPopup(List<DashboardView.Announcement> items) {
        if (announcementPopupOpen || isFinishing() || isDestroyed() || dashboard == null
                || dashboard.getVisibility() != View.VISIBLE || dashboardView == null
                || !dashboardView.isHomePageSelected() || startupAnimation != null || !hasWindowFocus()) return;
        Set<String> shown = new HashSet<>(getSharedPreferences("rollcall_announcements", MODE_PRIVATE)
                .getStringSet("shown_popup_ids", Collections.emptySet()));
        for (DashboardView.Announcement item : items) {
            if (!item.showPopup || !"unread".equals(item.readState) || shown.contains(item.id)) continue;
            LinearLayout sheet = new LinearLayout(this);
            sheet.setOrientation(LinearLayout.VERTICAL);
            sheet.setPadding(dp(22), dp(22), dp(22), dp(18));
            sheet.setBackground(background(SURFACE, BORDER, palette.cardRadius));
            LinearLayout eyebrowRow = new LinearLayout(this);
            eyebrowRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView eyebrow = text("ROLLCALL  /  UPDATE", 10, HIGHLIGHT, Typeface.BOLD);
            eyebrow.setLetterSpacing(.09f);
            eyebrowRow.addView(eyebrow, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView newLabel = text("NEW", 10, BUTTON_TEXT, Typeface.BOLD);
            newLabel.setPadding(dp(9), dp(5), dp(9), dp(5));
            newLabel.setBackground(background(BUTTON, BUTTON, 20));
            eyebrowRow.addView(newLabel);
            sheet.addView(eyebrowRow);
            TextView title = text(item.title, 22, INK, Typeface.BOLD);
            title.setLineSpacing(dp(1), 1f);
            sheet.addView(title, topMargin(-1, -2, 12));
            TextView body = text(item.body, 15, MUTED, Typeface.NORMAL);
            body.setLineSpacing(dp(4), 1f);
            sheet.addView(body, topMargin(-1, -2, 4));
            TextView savedHint = text("You can find this again in More  ·  Updates", 12, MUTED, Typeface.NORMAL);
            sheet.addView(savedHint, topMargin(-1, -2, 20));
            announcementPopupOpen = true;
            AlertDialog dialog = new AlertDialog.Builder(this, cloudDialogTheme()).setView(sheet)
                    .setPositiveButton("Got it", (dialogInterface, which) -> saveAnnouncementReceipt(item.id, "read"))
                    .setNegativeButton("Later", null)
                    .create();
            dialog.setOnDismissListener(ignored -> announcementPopupOpen = false);
            dialog.show();
            if (dialog.getWindow() != null) {
                int width = Math.min(dp(420), getResources().getDisplayMetrics().widthPixels - dp(32));
                dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            shown.add(item.id);
            getSharedPreferences("rollcall_announcements", MODE_PRIVATE).edit()
                    .putStringSet("shown_popup_ids", shown).apply();
            return;
        }
    }

    private void saveAnnouncementReceipt(String campaignId, String receiptState) {
        if (BuildConfig.MYCAMU_ONLY) return;
        FirebaseUser user = currentCloudUser();
        if (user == null || !user.isEmailVerified()) return;
        user.getIdToken(false).addOnSuccessListener(token -> new Thread(() -> {
            try {
                CloudAccountClient.setAnnouncementReceipt(token.getToken(), campaignId, receiptState);
                handler.post(this::refreshAnnouncements);
            } catch (Exception error) {
                handler.post(() -> {
                    announcementsError = "Unable to save the update status.";
                    announcementsLoading = false;
                    if (dashboardView != null) render(LiveSnapshotStore.get());
                });
            }
        }, "rollcall-announcement-receipt").start()).addOnFailureListener(this, error -> {
            announcementsError = "Sign in again to save the update status.";
            if (dashboardView != null) render(LiveSnapshotStore.get());
        });
    }

    @Override protected void onResume() {
        super.onResume();
        String launchChallenge = BuildConfig.MYCAMU_ONLY || getIntent() == null ? null : getIntent().getStringExtra("rollcall_web_challenge_id");
        if (launchChallenge != null) {
            getIntent().removeExtra("rollcall_web_challenge_id");
            getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).edit().putString("pending_web_challenge_id", launchChallenge).apply();
        }
        FirebaseUser cloudUser = currentCloudUser();
        handler.removeCallbacks(announcementRefresh);
        refreshAnnouncements();
        handler.postDelayed(announcementRefresh, 60_000L);
        if (cloudUser != null && (getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).getBoolean("registration_pending", false)
                || !CloudAccountClient.deviceId(this).equals(getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).getString("registered_device_id", ""))))
            cloudUser.reload().addOnCompleteListener(task -> { if (task.isSuccessful() && cloudUser.isEmailVerified()) registerCloudDevice(null); });
        String challengeId = BuildConfig.MYCAMU_ONLY ? "" : getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).getString("pending_web_challenge_id", "");
        if (!challengeId.isEmpty()) {
            getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).edit().remove("pending_web_challenge_id").apply();
            handler.postDelayed(() -> showPendingWebCode(challengeId), 2800L);
        }
        if (dashboardView != null && dashboard != null && dashboard.getVisibility() == View.VISIBLE)
            dashboardView.restoreSelectedPage();
        routeWidgetLaunch(getIntent());
        classRemindersEnabled = ClassReminderScheduler.enabled(this);
        ClassReminderScheduler.schedule(this, LiveSnapshotStore.get().timetable);
        updateReminderSettings();
        RollcallWidgets.refresh(this);
        forceForegroundSync = connectedOnce;
        handler.removeCallbacks(routeMonitor);
        handler.post(routeMonitor);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String challengeId = BuildConfig.MYCAMU_ONLY ? null : intent.getStringExtra("rollcall_web_challenge_id");
        intent.removeExtra("rollcall_web_challenge_id");
        getSharedPreferences("rollcall_cloud_account", MODE_PRIVATE).edit().remove("pending_web_challenge_id").apply();
        routeWidgetLaunch(intent);
        if (challengeId != null) handler.postDelayed(() -> showPendingWebCode(challengeId), 450L);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(routeMonitor);
        handler.removeCallbacks(announcementRefresh);
        if (BuildConfig.MYCAMU_ONLY) CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (myCamuConsentPage != null && myCamuConsentPage.getVisibility() == View.VISIBLE) deferMyCamuConsent();
        else if (dashboardView != null && dashboardView.closeMoreMenuForBack()) { /* Closed the More menu. */ }
        else if (dashboardView != null && dashboardView.closeOdDetailsForBack()) { /* Returned to the previous dashboard screen. */ }
        else if (kctPortalPage != null && kctPortalPage.getVisibility() == View.VISIBLE) showDashboard();
        else if (aboutPage != null && aboutPage.getVisibility() == View.VISIBLE) showDashboard();
        else if (profilePage != null && profilePage.getVisibility() == View.VISIBLE) showDashboard();
        else if (webPage != null && webPage.getVisibility() == View.VISIBLE) {
            if (connectedOnce) showDashboard();
            else if (webView != null && webView.canGoBack()) webView.goBack();
            else super.onBackPressed();
        }
        else if (dashboardView != null && !dashboardView.isHomePageSelected()) dashboardView.openWidgetPage(0);
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(routeMonitor);
        handler.removeCallbacks(pollResult);
        handler.removeCallbacks(syncTimeout);
        LiveSnapshotStore.setListener(null);
        if (webView != null) {
            if (webView.getParent() instanceof ViewGroup) ((ViewGroup) webView.getParent()).removeView(webView);
            webView.destroy();
            webView = null;
        }
        if (kctWebView != null) {
            if (kctWebView.getParent() instanceof ViewGroup) ((ViewGroup) kctWebView.getParent()).removeView(kctWebView);
            kctWebView.destroy();
            kctWebView = null;
        }
        super.onDestroy();
    }
}
