package com.neko.subvoz;


import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.database.Cursor;
import android.provider.MediaStore;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.*;
import android.widget.*;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.*;
import java.util.*;

public class MainActivity extends Activity {
 private Spinner language, region, voiceSpinner, styleSpinner, modeSpinner, speechStyleSpinner;
 private boolean applyingProfile=false, ttsReady=false; private int voiceOutputIndex=0;
 private TextView modelStatus, rateValue, pitchValue, sizeValue;
 private SeekBar rateSeek, pitchSeek, sizeSeek;
 private TextToSpeech tts; private final ArrayList<Voice> spanishVoices=new ArrayList<>();
 private android.content.SharedPreferences prefs;
 private static final int NAVY=Color.rgb(33,37,77), CYAN=Color.rgb(94,91,210), GOLD=Color.rgb(255,192,77);
 private static final String[] LANGUAGES={"Español","Inglés","Japonés","Chino","Coreano","Francés","Portugués"};
 private static final String[] ML_LANG={null,TranslateLanguage.ENGLISH,TranslateLanguage.JAPANESE,TranslateLanguage.CHINESE,TranslateLanguage.KOREAN,TranslateLanguage.FRENCH,TranslateLanguage.PORTUGUESE};
 @Override public void onCreate(Bundle b) {
  super.onCreate(b);prefs=getSharedPreferences("subvoz",MODE_PRIVATE);
  if(!prefs.getBoolean("readOriginalDefaultV2",false))prefs.edit().putInt("outputMode",1).putBoolean("readOriginalDefaultV2",true).apply();
  LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(Color.rgb(248,246,241));shell.setPadding(dp(16),dp(16),dp(16),dp(8));setContentView(shell);
  LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setPadding(dp(20),dp(18),dp(20),dp(18));hero.setBackground(round(NAVY,22));shell.addView(hero,new LinearLayout.LayoutParams(-1,-2));
  TextView brand=new TextView(this);brand.setText("SubVoz");brand.setTextColor(Color.WHITE);brand.setTextSize(28);brand.setTypeface(null,Typeface.BOLD);hero.addView(brand);
  TextView tagline=new TextView(this);tagline.setText("Tus subtítulos, en voz alta.");tagline.setTextColor(Color.rgb(220,226,242));tagline.setTextSize(15);LinearLayout.LayoutParams tlp=new LinearLayout.LayoutParams(-1,-2);tlp.topMargin=dp(3);hero.addView(tagline,tlp);
  TextView badge=new TextView(this);badge.setText("CAPTURA EN PANTALLA  ·  LECTURA EN VOZ ALTA");badge.setTextColor(NAVY);badge.setTextSize(10);badge.setTypeface(null,Typeface.BOLD);badge.setPadding(dp(9),dp(6),dp(9),dp(6));badge.setBackground(round(Color.rgb(231,224,255),20));LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-2,-2);blp.topMargin=dp(12);hero.addView(badge,blp);
  LinearLayout tabBar=new LinearLayout(this);tabBar.setOrientation(LinearLayout.HORIZONTAL);tabBar.setPadding(dp(5),dp(5),dp(5),dp(5));tabBar.setBackground(round(Color.WHITE,18));LinearLayout.LayoutParams tbp=new LinearLayout.LayoutParams(-1,-2);tbp.topMargin=dp(12);tbp.bottomMargin=dp(10);FrameLayout pageHost=new FrameLayout(this);shell.addView(pageHost,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout readRoot=new LinearLayout(this);readRoot.setOrientation(LinearLayout.VERTICAL);readRoot.setPadding(dp(4),dp(8),dp(4),dp(24));
  LinearLayout archiveRoot=new LinearLayout(this);archiveRoot.setOrientation(LinearLayout.VERTICAL);archiveRoot.setPadding(dp(4),dp(8),dp(4),dp(24));
  LinearLayout settingsRoot=new LinearLayout(this);settingsRoot.setOrientation(LinearLayout.VERTICAL);settingsRoot.setPadding(dp(4),dp(8),dp(4),dp(24));
  ScrollView readPage=new ScrollView(this);readPage.setFillViewport(true);readPage.addView(readRoot);pageHost.addView(readPage,new FrameLayout.LayoutParams(-1,-1));
  ScrollView archivePage=new ScrollView(this);archivePage.setFillViewport(true);archivePage.addView(archiveRoot);pageHost.addView(archivePage,new FrameLayout.LayoutParams(-1,-1));archivePage.setVisibility(View.GONE);
  ScrollView settingsPage=new ScrollView(this);settingsPage.setFillViewport(true);settingsPage.addView(settingsRoot);pageHost.addView(settingsPage,new FrameLayout.LayoutParams(-1,-1));settingsPage.setVisibility(View.GONE);
  shell.addView(tabBar,tbp);
  final ScrollView[] pages={readPage,archivePage,settingsPage};final Button[] tabButtons=new Button[3];String[] tabNames={"Leer","Archivos","Ajustes"};
  for(int i=0;i<tabNames.length;i++){final int index=i;Button tab=button(tabNames[i],i==0);tab.setTextSize(13);tab.setMinHeight(dp(42));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i>0)lp.leftMargin=dp(4);tabBar.addView(tab,lp);tabButtons[i]=tab;tab.setOnClickListener(v->{for(int j=0;j<pages.length;j++){pages[j].setVisibility(j==index?View.VISIBLE:View.GONE);tabButtons[j].setTextColor(j==index?Color.WHITE:NAVY);tabButtons[j].setBackground(round(j==index?NAVY:Color.rgb(246,244,239),14));}if(index==1)loadArchive();});}
  LinearLayout root=readRoot;
  TextView exportHint=new TextView(this);exportHint.setText("Lee subtítulos visibles en voz alta. Guarda TXT, SRT o MP3 en el idioma de lectura.");exportHint.setTextColor(Color.rgb(59,64,83));exportHint.setTextSize(13);exportHint.setPadding(dp(14),dp(12),dp(14),dp(12));exportHint.setBackground(round(Color.rgb(239,235,250),15));root.addView(exportHint,fieldMargins());
  sectionTitle(root,"Modo de funcionamiento","Lee subtítulos en su idioma o elige la traducción experimental al español.");
  modeSpinner=new Spinner(this);modeSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Leer subtítulos en su idioma · sin traducir","Traducir subtítulos al español · experimental"}));styleSpinner(modeSpinner);root.addView(modeSpinner,fieldMargins());modeSpinner.setSelection(prefs.getInt("outputMode",1)==1?0:1);
  sectionTitle(root,"Idioma de subtítulos","Elige el idioma de los subtítulos visibles.");
  language=new Spinner(this);language.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,LANGUAGES));styleSpinner(language);root.addView(language,fieldMargins());language.setSelection(prefs.getInt("source",1));language.setOnItemSelectedListener(new SimpleSelect(()->{refreshModelStatus();loadSpanishVoices();}));
  TextView regionLabel=smallLabel("Zona de lectura: ajusta el centro de la franja");root.addView(regionLabel);
  region=new Spinner(this);region.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Abajo · franja inferior","Centro · franja central","Arriba · franja superior","Personalizada · usar ajuste fino"}));styleSpinner(region);root.addView(region,fieldMargins());region.setSelection(prefs.getInt("region",0));region.setOnItemSelectedListener(new SimpleSelect(()->prefs.edit().putInt("region",region.getSelectedItemPosition()).apply()));
  root=settingsRoot;
  sectionTitle(root,"Ajustes","Personaliza idiomas, voces y apariencia de los subtítulos.");
  TextView modelHeading=smallLabel("Modelo de traducción (solo para modo experimental)");root.addView(modelHeading);
  modelStatus=new TextView(this);modelStatus.setTextColor(Color.rgb(89,101,121));modelStatus.setTextSize(14);root.addView(modelStatus,fieldMargins());
  LinearLayout modelButtons=new LinearLayout(this);Button download=button("Descargar traducción",true);modelButtons.addView(download,new LinearLayout.LayoutParams(0,-2,1));Button remove=button("Borrar modelo",false);LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(0,-2,1);rlp.leftMargin=dp(8);modelButtons.addView(remove,rlp);root.addView(modelButtons,fieldMargins());download.setOnClickListener(v->downloadSelectedModel());remove.setOnClickListener(v->deleteSelectedModel());
  TextView voiceLabel=smallLabel("Voz de lectura de Android");root.addView(voiceLabel);
  voiceSpinner=new Spinner(this);voiceSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Buscando voces…"}));styleSpinner(voiceSpinner);root.addView(voiceSpinner,fieldMargins());
  tts=new TextToSpeech(this,result->{if(result==TextToSpeech.SUCCESS){ttsReady=true;loadSpanishVoices();}});
  Button test=button("Escuchar voz de prueba",false);root.addView(test,fieldMargins());test.setOnClickListener(v->testVoice());
  Button androidTts=button("Administrar o descargar voces de Android",false);root.addView(androidTts,fieldMargins());androidTts.setOnClickListener(v->{try{startActivity(new Intent("com.android.settings.TTS_SETTINGS"));}catch(Exception e){Toast.makeText(this,"Abre Ajustes de Android → Síntesis de voz",Toast.LENGTH_LONG).show();}});
  sectionTitle(root,"Estilo de voz","Perfiles rápidos; puedes ajustar velocidad y tono manualmente debajo.");
  speechStyleSpinner=new Spinner(this);speechStyleSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Natural · equilibrada","Tranquila · pausada y suave","Enérgica · rápida y más aguda","Grave/seria · lenta y más grave","Personalizada · ajustes manuales"}));styleSpinner(speechStyleSpinner);root.addView(speechStyleSpinner,fieldMargins());speechStyleSpinner.setSelection(Math.max(0,Math.min(4,prefs.getInt("voiceStyle",4))));
  TextView voiceStyleNote=smallLabel("El timbre y la emoción dependen de las voces instaladas; estos perfiles solo ajustan velocidad y tono.");voiceStyleNote.setTextSize(13);root.addView(voiceStyleNote,fieldMargins());
  speechStyleSpinner.setOnItemSelectedListener(new SimpleSelect(()->{int profile=speechStyleSpinner.getSelectedItemPosition();prefs.edit().putInt("voiceStyle",profile).apply();if(!applyingProfile&&profile<4)applyVoiceProfile(profile);}));
  rateSeek=addSeek(root,"Velocidad",0,100,prefs.getInt("rate",50),value->{float f=.55f+value/100f*1.05f;rateValue.setText(String.format(Locale.getDefault(),"%.2fx",f));prefs.edit().putInt("rate",value).apply();});
  pitchSeek=addSeek(root,"Tono",0,100,prefs.getInt("pitch",50),value->{float f=.65f+value/100f*0.7f;pitchValue.setText(String.format(Locale.getDefault(),"%.2fx",f));prefs.edit().putInt("pitch",value).apply();});
  applyVoiceProfile(Math.max(0,Math.min(4,prefs.getInt("voiceStyle",4))));
  TextView styleLabel=smallLabel("Estilo de subtítulos flotantes");root.addView(styleLabel);
  styleSpinner=new Spinner(this);styleSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Oscuro · alto contraste","Claro · fondo blanco","Cian · fondo azul verdoso"}));styleSpinner.setBackground(round(Color.WHITE,13));root.addView(styleSpinner,fieldMargins());styleSpinner.setSelection(prefs.getInt("style",0));styleSpinner.setOnItemSelectedListener(new SimpleSelect(()->prefs.edit().putInt("style",styleSpinner.getSelectedItemPosition()).apply()));
  sizeSeek=addSeek(root,"Tamaño del texto flotante",12,24,prefs.getInt("textSize",16),value->{sizeValue.setText(value+" sp");prefs.edit().putInt("textSize",value).apply();});
  SeekBar position=new SeekBar(this);sectionTitle(root,"Zona personalizada","Ajusta el centro vertical de la franja que SubVoz revisa.");position.setMax(60);position.setProgress(prefs.getInt("zone",30));root.addView(position,fieldMargins());TextView posVal=smallLabel("Centro de franja: "+(20+position.getProgress())+"% de la pantalla");root.addView(posVal);position.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean u){posVal.setText("Centro de franja: "+(20+p)+"% de la pantalla");if(u)prefs.edit().putInt("zone",p).apply();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
  TextView note=new TextView(this);note.setText("SubVoz lee los subtítulos visibles en el idioma elegido. Para leer sin traducir, instala una voz de ese idioma en Ajustes de Android → Síntesis de voz. La traducción al español es opcional y puede equivocarse.");note.setTextColor(Color.rgb(70,83,105));note.setTextSize(13);note.setPadding(dp(14),dp(13),dp(14),dp(13));note.setBackground(round(Color.rgb(229,247,251),14));root.addView(note,fieldMargins());
  Button applySettings=button("Actualizar ajustes",true);root.addView(applySettings,fieldMargins());applySettings.setOnClickListener(v->{saveCurrentSettings();Toast.makeText(this,"Ajustes actualizados. Detén y vuelve a iniciar la lectura para aplicarlos.",Toast.LENGTH_LONG).show();});
  root=readRoot;
  sectionTitle(root,"Permisos","Se requieren para capturar la pantalla compartida y mostrar la ventana flotante.");Button permission=button("1   Permitir ventana flotante",false);root.addView(permission,fieldMargins());permission.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
  Button start=button("2   Iniciar lectura",true);root.addView(start,fieldMargins());start.setOnClickListener(v->confirmCapture());
  modeSpinner.setOnItemSelectedListener(new SimpleSelect(()->{int untranslated=modeSpinner.getSelectedItemPosition()==0?1:0;prefs.edit().putInt("outputMode",untranslated).putInt("mode",0).apply();loadSpanishVoices();}));
  Button stop=button("Detener lectura",false);root.addView(stop,fieldMargins());stop.setOnClickListener(v->stopService(new Intent(this,CaptureService.class)));
  sectionTitle(archiveRoot,"Archivos creados","Tus exportaciones recientes de Descargas/SubVoz.");
  TextView archiveIntro=new TextView(this);archiveIntro.setText("Abre un archivo con otra aplicación o compártelo desde aquí.");archiveIntro.setTextColor(Color.rgb(92,92,105));archiveIntro.setTextSize(13);archiveRoot.addView(archiveIntro,fieldMargins());
  Button refresh=button("Actualizar archivos",false);archiveRoot.addView(refresh,fieldMargins());refresh.setOnClickListener(v->loadArchive());
  archiveList=new LinearLayout(this);archiveList.setOrientation(LinearLayout.VERTICAL);archiveRoot.addView(archiveList,new LinearLayout.LayoutParams(-1,-2));loadArchive();
  refreshModelStatus();
 }
 private LinearLayout archiveList;
 private void loadArchive(){
  if(archiveList==null)return;archiveList.removeAllViews();
  if(android.os.Build.VERSION.SDK_INT<29){addArchiveMessage("La lista de archivos de Descargas requiere Android 10 o posterior.");return;}
  String[] columns={MediaStore.Files.FileColumns._ID,MediaStore.Files.FileColumns.DISPLAY_NAME,MediaStore.Files.FileColumns.MIME_TYPE,MediaStore.Files.FileColumns.DATE_MODIFIED,MediaStore.Files.FileColumns.RELATIVE_PATH};
  String selection=MediaStore.Files.FileColumns.RELATIVE_PATH+" LIKE ? AND ("+MediaStore.Files.FileColumns.DISPLAY_NAME+" LIKE ? OR "+MediaStore.Files.FileColumns.DISPLAY_NAME+" LIKE ? OR "+MediaStore.Files.FileColumns.DISPLAY_NAME+" LIKE ?)";
  String[] args={"%SubVoz%","%.srt","%.txt","%.mp3"};int found=0;
  try(Cursor c=getContentResolver().query(MediaStore.Files.getContentUri("external"),columns,selection,args,MediaStore.Files.FileColumns.DATE_MODIFIED+" DESC")){
   if(c!=null){int idCol=c.getColumnIndex(MediaStore.Files.FileColumns._ID),nameCol=c.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME),mimeCol=c.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE),dateCol=c.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED),pathCol=c.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH);
    while(c.moveToNext()){String name=c.getString(nameCol);if(name==null)continue;String low=name.toLowerCase(Locale.ROOT);if(!(low.endsWith(".srt")||low.endsWith(".txt")||low.endsWith(".mp3")))continue;String path=pathCol>=0?c.getString(pathCol):"";if(path==null||!path.toLowerCase(Locale.ROOT).contains("subvoz"))continue;
     long id=c.getLong(idCol);Uri uri=Uri.withAppendedPath(MediaStore.Files.getContentUri("external"),Long.toString(id));String mime=mimeCol>=0?c.getString(mimeCol):null;if(mime==null||mime.isEmpty())mime=low.endsWith(".mp3")?"audio/mpeg":"text/plain";long stamp=dateCol>=0?c.getLong(dateCol):0;addArchiveFile(name,path,stamp,uri,mime);found++;
    }
   }
  }catch(Exception e){addArchiveMessage("No se pudieron consultar las descargas. Revisa el permiso de archivos o vuelve a intentarlo.");return;}
  if(found==0)addArchiveMessage("Todavía no hay archivos SRT, TXT o MP3 en Descargas/SubVoz. Inicia una lectura y usa Guardar en la ventana flotante.");
 }
 private void addArchiveMessage(String message){TextView t=new TextView(this);t.setText(message);t.setTextColor(Color.rgb(89,101,121));t.setTextSize(14);t.setPadding(dp(16),dp(18),dp(16),dp(18));t.setBackground(round(Color.WHITE,16));archiveList.addView(t,fieldMargins());}
 private void addArchiveFile(String name,String path,long timestamp,Uri uri,String mime){
  LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(13),dp(14),dp(12));card.setBackground(round(Color.WHITE,17));LinearLayout.LayoutParams cp=fieldMargins();archiveList.addView(card,cp);
  TextView title=new TextView(this);String ext=name.substring(name.lastIndexOf('.')+1).toUpperCase(Locale.ROOT);title.setText(ext+"   ·   "+name);title.setTextColor(NAVY);title.setTextSize(14);title.setTypeface(null,Typeface.BOLD);card.addView(title);
  String date=timestamp>0?android.text.format.DateFormat.getMediumDateFormat(this).format(new Date(timestamp*1000L))+" · "+android.text.format.DateFormat.getTimeFormat(this).format(new Date(timestamp*1000L)):"Fecha desconocida";
  TextView detail=new TextView(this);detail.setText(date+"\n"+path);detail.setTextColor(Color.rgb(104,105,117));detail.setTextSize(12);LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,-2);dp.topMargin=dp(5);card.addView(detail,dp);
  LinearLayout actions=new LinearLayout(this);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(8);card.addView(actions,ap);Button open=button("Abrir",true);Button share=button("Compartir",false);actions.addView(open,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,-2,1);sp.leftMargin=dp(8);actions.addView(share,sp);
  open.setOnClickListener(v->{Intent view=new Intent(Intent.ACTION_VIEW);view.setDataAndType(uri,mime);view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(view,"Abrir archivo"));}catch(Exception e){Toast.makeText(this,"No hay una aplicación para abrir este archivo.",Toast.LENGTH_LONG).show();}});
  share.setOnClickListener(v->{Intent send=new Intent(Intent.ACTION_SEND);send.setType(mime);send.putExtra(Intent.EXTRA_STREAM,uri);send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(Intent.createChooser(send,"Compartir archivo"));}catch(Exception e){Toast.makeText(this,"No se pudo compartir el archivo.",Toast.LENGTH_LONG).show();}});
 }
 private class SimpleSelect implements AdapterView.OnItemSelectedListener{Runnable action;SimpleSelect(Runnable r){action=r;}public void onItemSelected(AdapterView<?> a,View v,int p,long id){action.run();}public void onNothingSelected(AdapterView<?> a){}}
 private int voiceLanguage(){return modeSpinner!=null&&modeSpinner.getSelectedItemPosition()==1?0:(language==null?0:Math.max(0,language.getSelectedItemPosition()));}
 private Locale voiceLocale(int i){switch(i){case 1:return Locale.ENGLISH;case 2:return Locale.JAPANESE;case 3:return Locale.CHINESE;case 4:return Locale.KOREAN;case 5:return Locale.FRENCH;case 6:return new Locale("pt");default:return new Locale("es");}}
 private void loadSpanishVoices(){
  if(!ttsReady||tts==null||voiceSpinner==null)return;
  voiceOutputIndex=voiceLanguage(); String lang=voiceLocale(voiceOutputIndex).getLanguage();
  spanishVoices.clear(); if(tts.getVoices()!=null)for(Voice v:tts.getVoices())if(lang.equals(v.getLocale().getLanguage()))spanishVoices.add(v);
  Collections.sort(spanishVoices,(a,b)->{int net=Boolean.compare(a.isNetworkConnectionRequired(),b.isNetworkConnectionRequired());return net!=0?net:a.getName().compareToIgnoreCase(b.getName());});
  ArrayList<String> names=new ArrayList<>();for(Voice v:spanishVoices)names.add(v.getName()+(v.isNetworkConnectionRequired()?" · en línea":" · sin conexión"));
  if(names.isEmpty())names.add("No hay voces para "+LANGUAGES[voiceOutputIndex]);
  voiceSpinner.setOnItemSelectedListener(null);voiceSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));
  String saved=prefs.getString("voice_"+lang,voiceOutputIndex==0?prefs.getString("voice",""):"");
  for(int i=0;i<spanishVoices.size();i++)if(spanishVoices.get(i).getName().equals(saved)){voiceSpinner.setSelection(i);break;}
  voiceSpinner.setOnItemSelectedListener(new SimpleSelect(()->saveVoice()));
 }
 private void testVoice(){
  if(tts==null||!ttsReady||spanishVoices.isEmpty()){new AlertDialog.Builder(this).setMessage("No se encontró una voz para este idioma. Instala una en Ajustes de Android → Síntesis de voz.").setPositiveButton("Abrir ajustes",(d,w)->startActivity(new Intent("com.android.settings.TTS_SETTINGS"))).setNegativeButton("Cerrar",null).show();return;}
  saveVoice();int selected=voiceSpinner.getSelectedItemPosition();if(selected>=0&&selected<spanishVoices.size())tts.setVoice(spanishVoices.get(selected));
  float rate=.55f+prefs.getInt("rate",50)/100f*1.05f;float pitch=.65f+prefs.getInt("pitch",50)/100f*.7f;tts.setSpeechRate(rate);tts.setPitch(pitch);
  String[] samples={"Hola, esta es una prueba de voz de SubVoz.","Hello, this is a SubVoz voice test.","こんにちは、これは音声のテストです。","你好，这是语音测试。","안녕하세요, 음성 테스트입니다.","Bonjour, ceci est un test vocal.","Olá, este é um teste de voz."};tts.speak(samples[voiceOutputIndex],TextToSpeech.QUEUE_FLUSH,null,"test");
 }
 private void applyVoiceProfile(int profile){
  int rate=50,pitch=50;
  if(profile==1){rate=39;pitch=47;} else if(profile==2){rate=65;pitch=57;} else if(profile==3){rate=43;pitch=34;} else if(profile==4){return;}
  applyingProfile=true;try{prefs.edit().putInt("rate",rate).putInt("pitch",pitch).apply();if(rateSeek!=null)rateSeek.setProgress(rate);if(pitchSeek!=null)pitchSeek.setProgress(pitch);}finally{applyingProfile=false;}
 }
 private void saveVoice(){if(voiceSpinner==null)return;int p=voiceSpinner.getSelectedItemPosition();if(p>=0&&p<spanishVoices.size()){String lang=voiceLocale(voiceOutputIndex).getLanguage();prefs.edit().putString("voice_"+lang,spanishVoices.get(p).getName()).apply();}}
 private void refreshModelStatus(){if(modelStatus==null||language==null)return;int source=language.getSelectedItemPosition();if(source<=0){modelStatus.setText("Español: no necesita modelo de traducción.");return;}modelStatus.setText("Consultando estado del modelo…");TranslateRemoteModel model=new TranslateRemoteModel.Builder(ML_LANG[source]).build();RemoteModelManager.getInstance().isModelDownloaded(model).addOnSuccessListener(ok->{if(modelStatus!=null)modelStatus.setText((ok?"✓ Descargado · disponible sin conexión":"○ No descargado · requiere internet la primera vez")+"\nIdioma: "+LANGUAGES[source]);}).addOnFailureListener(e->{if(modelStatus!=null)modelStatus.setText("No se pudo consultar el modelo. Revisa la conexión.");});}
 private void downloadSelectedModel(){int source=language.getSelectedItemPosition();if(source<=0){Toast.makeText(this,"Español no necesita traducción",Toast.LENGTH_SHORT).show();return;}modelStatus.setText("Descargando modelo de "+LANGUAGES[source]+"…");TranslateRemoteModel model=new TranslateRemoteModel.Builder(ML_LANG[source]).build();RemoteModelManager.getInstance().download(model,new DownloadConditions.Builder().build()).addOnSuccessListener(v->{modelStatus.setText("✓ Modelo descargado; podrás traducir sin conexión.");Toast.makeText(this,"Descarga completada",Toast.LENGTH_LONG).show();}).addOnFailureListener(e->{modelStatus.setText("No se pudo descargar. Comprueba internet e inténtalo de nuevo.");});}
 private void deleteSelectedModel(){int source=language.getSelectedItemPosition();if(source<=0){Toast.makeText(this,"No hay modelo de español que borrar",Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle("Borrar modelo descargado").setMessage("Se eliminará el modelo de "+LANGUAGES[source]+". Para volver a traducir ese idioma tendrás que descargarlo otra vez.").setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->{TranslateRemoteModel model=new TranslateRemoteModel.Builder(ML_LANG[source]).build();RemoteModelManager.getInstance().deleteDownloadedModel(model).addOnSuccessListener(v->refreshModelStatus()).addOnFailureListener(e->modelStatus.setText("No se pudo borrar el modelo."));}).show();}
 private SeekBar addSeek(LinearLayout root,String title,int min,int max,int progress,java.util.function.IntConsumer changed){TextView label=smallLabel(title);root.addView(label);SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(Math.max(0,Math.min(max-min,progress-min)));root.addView(s,fieldMargins());TextView value=smallLabel("");root.addView(value);if(title.equals("Velocidad"))rateValue=value;else if(title.equals("Tono"))pitchValue=value;else sizeValue=value;changed.accept(s.getProgress()+min);s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){changed.accept(p+min);if(user&&!applyingProfile&&speechStyleSpinner!=null&&(title.equals("Velocidad")||title.equals("Tono")))speechStyleSpinner.setSelection(4);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});return s;}
 private void sectionTitle(LinearLayout root,String title,String subtitle){TextView t=new TextView(this);t.setText(title);t.setTextColor(NAVY);t.setTextSize(20);t.setTypeface(null,Typeface.BOLD);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(23);root.addView(t,p);TextView s=new TextView(this);s.setText(subtitle);s.setTextColor(Color.rgb(89,101,121));s.setTextSize(14);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(-1,-2);q.topMargin=dp(4);q.bottomMargin=dp(10);root.addView(s,q);}
 private TextView smallLabel(String value){TextView t=new TextView(this);t.setText(value);t.setTextColor(Color.rgb(52,64,86));t.setTextSize(14);t.setTypeface(null,Typeface.BOLD);return t;}
 private void styleSpinner(Spinner s){s.setPadding(dp(10),dp(8),dp(10),dp(8));s.setBackground(round(Color.WHITE,13));}
 private Button button(String text,boolean primary){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(null,Typeface.BOLD);b.setTextColor(primary?Color.WHITE:NAVY);b.setBackground(round(primary?NAVY:Color.rgb(255,255,255),15));return b;}
 private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private LinearLayout.LayoutParams fieldMargins(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);return p;}
 private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
 private void confirmCapture(){String details="Android mostrará su confirmación para compartir la pantalla. SubVoz procesa los píxeles visibles para leer subtítulos; no guarda ni sube vídeo o capturas. Algunas apps, Android o DRM pueden bloquear la captura.";new AlertDialog.Builder(this).setTitle("Permitir captura de pantalla").setMessage(details).setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->beginProjection()).show();}
 private void beginProjection(){if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"Activa primero el permiso de ventana flotante",Toast.LENGTH_LONG).show();return;}MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),123);}
 private void saveCurrentSettings(){if(language!=null)prefs.edit().putInt("source",language.getSelectedItemPosition()).apply();if(modeSpinner!=null){int untranslated=modeSpinner.getSelectedItemPosition()==0?1:0;prefs.edit().putInt("outputMode",untranslated).putInt("mode",0).apply();}if(region!=null)prefs.edit().putInt("region",region.getSelectedItemPosition()).apply();if(voiceSpinner!=null)saveVoice();if(styleSpinner!=null)prefs.edit().putInt("style",styleSpinner.getSelectedItemPosition()).apply();if(speechStyleSpinner!=null)prefs.edit().putInt("voiceStyle",speechStyleSpinner.getSelectedItemPosition()).apply();prefs.edit().putInt("rate",rateSeek==null?50:rateSeek.getProgress()).putInt("pitch",pitchSeek==null?50:pitchSeek.getProgress()).putInt("textSize",sizeSeek==null?16:sizeSeek.getProgress()+12).apply();}
 @Override protected void onPause(){super.onPause();if(language!=null&&language.getSelectedItemPosition()>=0)prefs.edit().putInt("source",language.getSelectedItemPosition()).apply();if(region!=null&&region.getSelectedItemPosition()>=0)prefs.edit().putInt("region",region.getSelectedItemPosition()).apply();if(modeSpinner!=null)prefs.edit().putInt("outputMode",modeSpinner.getSelectedItemPosition()==0?1:0).putInt("mode",0).apply();if(voiceSpinner!=null)saveVoice();if(speechStyleSpinner!=null)prefs.edit().putInt("voiceStyle",speechStyleSpinner.getSelectedItemPosition()).apply();if(styleSpinner!=null)prefs.edit().putInt("style",styleSpinner.getSelectedItemPosition()).apply();}
 @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==123&&result==RESULT_OK&&data!=null){saveVoice();Intent i=new Intent(this,CaptureService.class);i.putExtra("code",result);i.putExtra("data",data);i.putExtra("source",language.getSelectedItemPosition());i.putExtra("region",region.getSelectedItemPosition());i.putExtra("zone",prefs.getInt("zone",30));i.putExtra("style",styleSpinner.getSelectedItemPosition());i.putExtra("textSize",prefs.getInt("textSize",16));i.putExtra("rate",prefs.getInt("rate",50));i.putExtra("pitch",prefs.getInt("pitch",50));i.putExtra("voiceStyle",prefs.getInt("voiceStyle",4));i.putExtra("voice",prefs.getString("voice_"+voiceLocale(voiceLanguage()).getLanguage(),voiceLanguage()==0?prefs.getString("voice",""):""));i.putExtra("mode",0);i.putExtra("translateSubtitles",modeSpinner.getSelectedItemPosition()==1);startForegroundService(i);}}
}

