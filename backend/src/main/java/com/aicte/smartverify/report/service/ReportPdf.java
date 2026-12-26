package com.aicte.smartverify.report.service;
import java.io.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Service;

/** Text-only template: no external resources, scripts, or embedded attachments. */
@Service
public class ReportPdf {
 public byte[] render(List<String> lines) {
  try (var document=new PDDocument(); var bytes=new ByteArrayOutputStream()) {
   var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);
   PDPageContentStream stream=null; float y=0; int page=0;
   try {
    for (String source:lines) {
     // Standard PDF font fallback is explicit rather than dropping unsupported characters silently.
     StringBuilder safe=new StringBuilder();
     for(int cp:String.valueOf(source).codePoints().toArray()) {
      String glyph=new String(Character.toChars(cp));
      try { font.encode(glyph); safe.append(glyph); }
      catch(IllegalArgumentException e) { safe.append(cp=='\n'?' ':'?'); }
     }
     String text=safe.toString().replaceAll("[\\r\\n\\t]"," ");
     var rows=new ArrayList<String>(); StringBuilder row=new StringBuilder();
     for(char ch:text.toCharArray()) {
      if(font.getStringWidth(row.toString()+ch)/1000*11>495) { rows.add(row.toString());row.setLength(0); }
      row.append(ch);
     }
     rows.add(row.toString());
     for(String line:rows) {
      if(stream==null || y<62) {
       if(stream!=null) stream.close();
       var p=new PDPage(PDRectangle.A4);document.addPage(p);stream=new PDPageContentStream(document,p);page++;
       draw(stream,font,9,50,35,"PramaanX | Reviewer copy | Page "+page);y=790;
       draw(stream,font,16,50,y,"PRAMAANX / VALIDATION REPORT");y-=35;
      }
      draw(stream,font,11,50,y,line);y-=16;
     }
     y-=7;
    }
   } finally { if(stream!=null)stream.close(); }
   document.getDocumentInformation().setTitle("PramaanX validation report");
   document.save(bytes);return bytes.toByteArray();
  } catch(IOException e) { throw new IllegalStateException("PDF report could not be generated",e); }
 }
 private void draw(PDPageContentStream s,PDFont font,int size,float x,float y,String text)throws IOException {
  s.beginText();s.setFont(font,size);s.newLineAtOffset(x,y);s.showText(text);s.endText();
 }
}
