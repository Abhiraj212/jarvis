package com.abhiraj.jarvis;

import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.speech.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.util.Base64;
import org.json.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG=Color.rgb(5,11,22), PANEL=Color.rgb(12,25,38), CYAN=Color.rgb(53,214,255), WHITE=Color.WHITE;
    private LinearLayout root, body, messages;
    private EditText prompt;
    private TextView status;
    private String endpoint, model;
    private static final String PREF="jarvis_config";
    private static final String KEY_ALIAS="jarvis_api_key_v1";
    private static final int PICK_IMAGE=4101, PICK_TEXT=4102;
    private TextView workOutput, thinkingMessage;
    private static final int REQ_MIC=7201;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        endpoint=getPreferences(0).getString("endpoint","https://openrouter.ai/api/v1/chat/completions");
        model=getPreferences(0).getString("model","openrouter/auto");
        showHome();
    }
    private GradientDrawable shape(int color,int stroke) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(18);
        if(stroke!=0)d.setStroke(1,stroke); return d;
    }
    private TextView label(String s,int size,int color) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private Button btn(String s) {
        Button b=new Button(this); b.setText(s); b.setTextColor(BG); b.setTextSize(13);
        b.setAllCaps(false); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD); b.setBackground(shape(CYAN,0));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=9; b.setLayoutParams(p); return b;
    }
    private EditText field(String hint,String value,boolean secret) {
        EditText e=new EditText(this); e.setSingleLine(true); e.setText(value); e.setHint(hint);
        e.setTextColor(WHITE); e.setHintTextColor(Color.GRAY); e.setPadding(14,10,14,10);
        e.setBackground(shape(PANEL,CYAN));
        if(secret)e.setInputType(129);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=12; e.setLayoutParams(p); return e;
    }
    private void shell(String title,String subtitle) {
        ScrollView scroll=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(1);
        root.setPadding(20,22,20,24); root.setBackgroundColor(BG); scroll.addView(root);
        TextView brand=label("◉  J.A.R.V.I.S",25,CYAN); brand.setGravity(Gravity.CENTER); root.addView(brand);
        TextView sub=label(subtitle,11,Color.LTGRAY); sub.setGravity(Gravity.CENTER); root.addView(sub);
        space(root,16); root.addView(label(title,19,WHITE)); space(root,12);
        status=label("● SYSTEM READY",12,Color.rgb(120,235,170)); status.setPadding(12,12,12,12);
        status.setBackground(shape(PANEL,CYAN)); root.addView(status); space(root,14);
        setContentView(scroll);
    }
    private void space(LinearLayout l,int h){ View v=new View(this); l.addView(v,new LinearLayout.LayoutParams(1,h)); }
    private void nav() {
        space(root,16);
        Button home=btn("⌂  HOME"); root.addView(home); home.setOnClickListener(v->showHome());
        Button chat=btn("✧  AI CHAT"); root.addView(chat); chat.setOnClickListener(v->showChat());
        Button settings=btn("⚙  AI PROVIDER SETTINGS"); root.addView(settings); settings.setOnClickListener(v->showSettings());
        Button studio=btn("▤  OCR & FILE STUDIO"); root.addView(studio); studio.setOnClickListener(v->showOcr());
        Button research=btn("◎  WEB RESEARCH"); root.addView(research); research.setOnClickListener(v->showResearch());
    }
    private void showHome() {
        shell("COMMAND CENTER","OFFLINE-FIRST PERSONAL ASSISTANT");
        TextView hero=label("YOUR ASSISTANT. YOUR MODELS. YOUR CONTROL.",15,CYAN); root.addView(hero);
        TextView desc=label("Local actions run first. Connect an AI provider only when you configure one. Internet features need a connection.",13,WHITE);
        desc.setTypeface(Typeface.DEFAULT); root.addView(desc); space(root,18);
        Button c=btn("OPEN AI CHAT"); root.addView(c); c.setOnClickListener(v->showChat());
        Button s=btn("CONFIGURE AI PROVIDER"); root.addView(s); s.setOnClickListener(v->showSettings());
        Button yt=btn("OPEN YOUTUBE"); root.addView(yt); yt.setOnClickListener(v->openApp("com.google.android.youtube","https://youtube.com"));
        Button wa=btn("OPEN WHATSAPP"); root.addView(wa); wa.setOnClickListener(v->openApp("com.whatsapp","https://whatsapp.com"));
        Button web=btn("SEARCH THE WEB"); root.addView(web); web.setOnClickListener(v->searchWeb(""));
        Button voice=btn("VOICE COMMAND"); root.addView(voice); voice.setOnClickListener(v->listen());
        Button ocr=btn("OCR & FILE STUDIO"); root.addView(ocr); ocr.setOnClickListener(v->showOcr());
        Button research=btn("WEB RESEARCH"); root.addView(research); research.setOnClickListener(v->showResearch());
        space(root,12); root.addView(label("MODULE STATUS",14,CYAN));
        TextView modules=label("✓ Local command router\n✓ Configurable AI chat foundation\n✓ Provider/model settings\n○ OCR and document extraction\n○ Web research with citations\n○ Local GGUF model runtime\n○ Assistant role / Home activation\n○ File and image analysis",13,WHITE);
        modules.setTypeface(Typeface.DEFAULT); modules.setPadding(14,14,14,14); modules.setBackground(shape(PANEL,0)); root.addView(modules);
        nav();
    }
    private void showChat() {
        shell("AI CHAT","LOCAL COMMANDS FIRST • CLOUD AI OPTIONAL");
        messages=new LinearLayout(this); messages.setOrientation(1); root.addView(messages);
        addMessage("JARVIS","Ready. Try: open YouTube, open WhatsApp, search [topic], or ask an AI question after configuring a provider.");
        prompt=field("Message JARVIS…","",false); root.addView(prompt);
        Button send=btn("SEND MESSAGE"); root.addView(send); send.setOnClickListener(v->sendPrompt());
        Button mic=btn("SPEAK"); root.addView(mic); mic.setOnClickListener(v->listen());
        nav();
    }
    private void addMessage(String who,String text) {
        if(messages==null)return;
        TextView t=label(who+"\n"+text,14,who.equals("JARVIS")?CYAN:WHITE);
        t.setTypeface(Typeface.DEFAULT); t.setPadding(13,12,13,12); t.setBackground(shape(PANEL,0));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=9; messages.addView(t,p);
    }
    private void sendPrompt() {
        if(prompt==null)return; String q=prompt.getText().toString().trim(); if(q.isEmpty())return;
        prompt.setText(""); addMessage("YOU",q);
        if(routeLocal(q))return;
        String apiKey=readSecret();
        if(apiKey.isEmpty()&&!isLocalEndpoint(endpoint)){addMessage("JARVIS","No AI provider configured. Open AI Provider Settings and add your own API endpoint, model and key. Local commands still work offline.");return;}
        thinkingMessage=label("JARVIS\\nThinking…",14,CYAN); thinkingMessage.setTypeface(Typeface.DEFAULT); thinkingMessage.setPadding(13,12,13,12); thinkingMessage.setBackground(shape(PANEL,0)); messages.addView(thinkingMessage);
        final String ep=endpoint, md=model, key=apiKey;
        new Thread(()->{
            String answer;
            try { answer=askProvider(ep,md,key,q); }
            catch(Exception e){answer="AI request failed: "+e.getMessage();}
            final String out=answer;
            runOnUiThread(()->{if(thinkingMessage!=null&&thinkingMessage.getParent()==messages)messages.removeView(thinkingMessage);addMessage("JARVIS",out);});
        }).start();
    }
    private boolean routeLocal(String q) {
        String s=q.toLowerCase(Locale.ROOT);
        if(s.equals("hi")||s.equals("hello")||s.contains("hey jarvis")){addMessage("JARVIS","Hello. Local command router is active.");return true;}
        if(s.contains("open youtube")||s.equals("youtube")){openApp("com.google.android.youtube","https://youtube.com");addMessage("JARVIS","Opening YouTube.");return true;}
        if(s.contains("open whatsapp")||s.equals("whatsapp")){openApp("com.whatsapp","https://whatsapp.com");addMessage("JARVIS","Opening WhatsApp.");return true;}
        if(s.startsWith("search ")){searchWeb(q.substring(7));addMessage("JARVIS","Opening web search.");return true;}
        if(s.startsWith("call ")){String n=q.substring(5).replaceAll("[^+0-9]","");startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+n)));addMessage("JARVIS","Opened dialer. Review before calling.");return true;}
        return false;
    }
    private boolean isLocalEndpoint(String ep){return ep!=null&&(ep.startsWith("http://127.0.0.1")||ep.startsWith("http://localhost"));}
    private String askProvider(String ep,String md,String key,String q)throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(ep).openConnection();
        c.setRequestMethod("POST"); c.setConnectTimeout(15000); c.setReadTimeout(45000); c.setDoOutput(true);
        c.setRequestProperty("Content-Type","application/json"); if(key!=null&&!key.isEmpty())c.setRequestProperty("Authorization","Bearer "+key);
        JSONObject msg=new JSONObject(); msg.put("role","user"); msg.put("content",q);
        JSONObject payload=new JSONObject(); payload.put("model",md); payload.put("messages",new JSONArray().put(msg));
        payload.put("temperature",0.4); payload.put("max_tokens",700);
        OutputStream os=c.getOutputStream(); os.write(payload.toString().getBytes("UTF-8")); os.close();
        int code=c.getResponseCode(); InputStream is=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] buf=new byte[2048]; int n;
        while((n=is.read(buf))!=-1)out.write(buf,0,n); is.close(); c.disconnect();
        JSONObject result=new JSONObject(new String(out.toByteArray(),"UTF-8"));
        if(code<200||code>=300)throw new Exception("HTTP "+code+": "+result.optString("error","Provider error"));
        return result.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content","No response");
    }
    private void showSettings() {
        shell("AI PROVIDER MANAGER","OPENAI-COMPATIBLE API • KEY STORED LOCALLY");
        root.addView(label("API endpoint",13,CYAN));
        EditText ep=field("https://openrouter.ai/api/v1/chat/completions",endpoint,false); root.addView(ep);
        root.addView(label("Model ID",13,CYAN));
        EditText md=field("Provider model ID",model,false); root.addView(md);
        root.addView(label("API key",13,CYAN));
        EditText key=field("Paste your key here. Never share it in chat.", "",true); root.addView(key);
        Button save=btn("SAVE PROVIDER SETTINGS"); root.addView(save);
        save.setOnClickListener(v->{
            String e=ep.getText().toString().trim(), m=md.getText().toString().trim(), k=key.getText().toString().trim();
            boolean local=e.startsWith("http://127.0.0.1")||e.startsWith("http://localhost"); if((!e.startsWith("https://")&&!local)||m.isEmpty()){status.setText("Use HTTPS, or localhost HTTP for a local Termux server, and enter a model ID.");return;}
            try { if(!k.isEmpty())saveSecret(k); endpoint=e; model=m;
                getPreferences(0).edit().putString("endpoint",e).putString("model",m).apply();
                status.setText("Settings saved on this device."); key.setText("");
            } catch(Exception ex){status.setText("Could not securely save key: "+ex.getMessage());}
        });
        Button clear=btn("CLEAR SAVED API KEY"); root.addView(clear);
        clear.setOnClickListener(v->{try{deleteSecret();status.setText("Saved key cleared.");}catch(Exception e){status.setText("Could not clear key.");}});
        TextView note=label("Use a provider you trust. API usage may cost money. For a local Termux llama-server, set endpoint to http://127.0.0.1:8080/v1/chat/completions and model to the server model ID. Local HTTP is accepted only for localhost. API key is encrypted with Android Keystore on supported devices.",12,Color.LTGRAY);
        note.setTypeface(Typeface.DEFAULT); root.addView(note); nav();
    }
    private void saveSecret(String value)throws Exception {
        java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
        javax.crypto.SecretKey secret;
        if(ks.containsAlias(KEY_ALIAS))secret=(javax.crypto.SecretKey)ks.getKey(KEY_ALIAS,null);
        else {
            javax.crypto.KeyGenerator kg=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");
            kg.init(new android.security.keystore.KeyGenParameterSpec.Builder(KEY_ALIAS,android.security.keystore.KeyProperties.PURPOSE_ENCRYPT|android.security.keystore.KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
            secret=kg.generateKey();
        }
        javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,secret);
        byte[] encrypted=cipher.doFinal(value.getBytes("UTF-8"));
        getPreferences(0).edit().putString("key_iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).putString("key_data",Base64.encodeToString(encrypted,Base64.NO_WRAP)).apply();
    }
    private String readSecret() {
        try {
            String iv=getPreferences(0).getString("key_iv",""), data=getPreferences(0).getString("key_data","");
            if(iv.isEmpty()||data.isEmpty())return "";
            java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
            javax.crypto.SecretKey secret=(javax.crypto.SecretKey)ks.getKey(KEY_ALIAS,null);
            javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE,secret,new javax.crypto.spec.GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(data,Base64.NO_WRAP)),"UTF-8");
        }catch(Exception e){return "";}
    }
    private void deleteSecret()throws Exception {
        getPreferences(0).edit().remove("key_iv").remove("key_data").apply();
        java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore"); ks.load(null); if(ks.containsAlias(KEY_ALIAS))ks.deleteEntry(KEY_ALIAS);
    }
    private void openApp(String pkg,String url) {
        try{Intent i=getPackageManager().getLaunchIntentForPackage(pkg); if(i==null)i=new Intent(Intent.ACTION_VIEW,Uri.parse(url)); startActivity(i);}
        catch(Exception e){status.setText("Could not open app.");}
    }
    private void searchWeb(String q) {
        try{Intent i=new Intent(Intent.ACTION_WEB_SEARCH); if(!q.isEmpty())i.putExtra(android.app.SearchManager.QUERY,q); startActivity(i);}
        catch(Exception e){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(q))));}
    }

    private void showOcr() {
        shell("OCR & FILE STUDIO","ON-DEVICE IMAGE OCR • EXPLICIT FILE PICKER");
        Button image=btn("PICK IMAGE AND EXTRACT TEXT"); root.addView(image);
        image.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_IMAGE);});
        Button file=btn("IMPORT TEXT DOCUMENT"); root.addView(file);
        file.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("text/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_TEXT);});
        Button ask=btn("ANALYZE EXTRACTED TEXT WITH AI"); root.addView(ask);
        ask.setOnClickListener(v->{String t=workOutput==null?"":workOutput.getText().toString();if(t.trim().isEmpty()){status.setText("Import an image or text file first.");return;}askFromStudio(t);});
        workOutput=label("Choose an image for on-device OCR or a text document. Files are opened only after you select them.",13,WHITE);
        workOutput.setTypeface(Typeface.DEFAULT);workOutput.setPadding(14,14,14,14);workOutput.setBackground(shape(PANEL,0));root.addView(workOutput);nav();
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        if(requestCode==PICK_IMAGE) {
            try {
                InputImage image=InputImage.fromFilePath(this,uri);
                TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
                if(workOutput!=null)workOutput.setText("Reading image on this device…");
                recognizer.process(image).addOnSuccessListener(result->{if(workOutput!=null)workOutput.setText(result.getText().isEmpty()?"No readable text found.":result.getText());recognizer.close();})
                .addOnFailureListener(e->{if(workOutput!=null)workOutput.setText("OCR failed: "+e.getMessage());recognizer.close();});
            } catch(Exception e){if(workOutput!=null)workOutput.setText("Could not open image: "+e.getMessage());}
        } else if(requestCode==PICK_TEXT) {
            try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1&&out.size()<500000)out.write(b,0,n);
                if(workOutput!=null)workOutput.setText(new String(out.toByteArray(),"UTF-8"));
            }catch(Exception e){if(workOutput!=null)workOutput.setText("Could not read document: "+e.getMessage());}
        }
    }
    private void showResearch() {
        shell("WEB RESEARCH","SEARCH THE WEB OR EXTRACT A PUBLIC WEB PAGE");
        EditText query=field("Search topic or paste https:// page URL","",false);root.addView(query);
        Button search=btn("SEARCH WEB");root.addView(search);search.setOnClickListener(v->{String q=query.getText().toString().trim();if(!q.isEmpty())searchWeb(q);});
        Button extract=btn("EXTRACT PAGE TEXT");root.addView(extract);extract.setOnClickListener(v->{String u=query.getText().toString().trim();if(!u.startsWith("https://")){status.setText("Enter a public HTTPS page URL.");return;}extractPage(u);});
        workOutput=label("Page extraction downloads public page text. It does not bypass logins, paywalls, or site restrictions.",13,WHITE);
        workOutput.setTypeface(Typeface.DEFAULT);workOutput.setPadding(14,14,14,14);workOutput.setBackground(shape(PANEL,0));root.addView(workOutput);nav();
    }
    private void extractPage(String address) {
        if(workOutput!=null)workOutput.setText("Fetching page…");
        new Thread(()->{String result;try{
            HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent","Mozilla/5.0 JARVIS Android");c.setInstanceFollowRedirects(true);
            int code=c.getResponseCode();if(code<200||code>=300)throw new Exception("HTTP "+code);
            InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;
            while((n=in.read(b))!=-1&&out.size()<350000)out.write(b,0,n);in.close();c.disconnect();
            String html=new String(out.toByteArray(),"UTF-8");
            html=html.replaceAll("(?is)<(script|style|noscript)[^>]*>.*?</\\1>"," ");
            result=html.replaceAll("(?s)<[^>]+>"," ").replace("&nbsp;"," ").replace("&amp;","&").replace("&lt;","<").replace("&gt;",">").replaceAll("\\s+"," ").trim();
            if(result.length()>12000)result=result.substring(0,12000)+"… [truncated]";
            if(result.isEmpty())result="No readable page text found.";
        }catch(Exception e){result="Page extraction failed: "+e.getMessage();}
        final String answer=result;runOnUiThread(()->{if(workOutput!=null)workOutput.setText(answer);});}).start();
    }
    private void askFromStudio(String text) {
        String key=readSecret();if(key.isEmpty()&&!isLocalEndpoint(endpoint)){status.setText("Configure an AI provider first. Extracted text remains on this device.");return;}
        final String q="Analyze the following extracted content. Give a concise summary and key points:\\n"+text.substring(0,Math.min(10000,text.length()));
        new Thread(()->{String answer;try{answer=askProvider(endpoint,model,key,q);}catch(Exception e){answer="Analysis failed: "+e.getMessage();}
            final String out=answer;runOnUiThread(()->{if(workOutput!=null)workOutput.setText(out);});}).start();
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode==REQ_MIC){if(grantResults.length>0&&grantResults[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)listen();else if(status!=null)status.setText("Microphone permission was not granted.");}}

    private void listen() {
        if(android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},REQ_MIC);return;}
        if(!SpeechRecognizer.isRecognitionAvailable(this)){status.setText("Speech recognition service unavailable.");return;}
        try {
            SpeechRecognizer r=SpeechRecognizer.createSpeechRecognizer(this);
            r.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){status.setText("Listening…");}
                public void onBeginningOfSpeech(){} public void onRmsChanged(float f){} public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){status.setText("Processing voice…");}
                public void onError(int e){status.setText("Voice error "+e);}
                public void onPartialResults(Bundle b){} public void onEvent(int e,Bundle b){}
                public void onResults(Bundle b){ArrayList<String>a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); if(a!=null&&!a.isEmpty()){if(prompt!=null){prompt.setText(a.get(0));sendPrompt();}else {String spoken=a.get(0); showChat(); prompt.setText(spoken); sendPrompt();}} r.destroy();}
            });
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH); i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true); r.startListening(i);
        }catch(Exception e){status.setText("Could not start voice recognition.");}
    }
}