package com.battleship.view;
import javax.swing.*;
import java.awt.*;
import java.io.File;

public class StickerHelper {
	//List of all 6 stickers
	public enum StickerType {
		LOSER("loser.png", "Loser! Ha-ha!"),
		COOL("cool.png", "Easy!"),
		SHOCK("shock.png", "Omg..."),
		ANGRY("angry.png", "Agh!"),
		CRY("cry.png", "Why..."),
		GG("gg.png", "Thanks!");
		
		public final String fileName;
		public final String caption;
		
		StickerType(String fileName, String caption) {
			this.fileName = fileName;
			this.caption = caption;
		}
	}
	
	//Loads an image from the stickers folder and resizes it to sizexsize
	public static ImageIcon loadSticker(StickerType type, int size) {
        File file = new File("stickers/" + type.fileName);
        if (!file.exists()) {
            System.out.println("File does not found: " + file.getAbsolutePath());
            return null;
        }
        ImageIcon rawIcon = new ImageIcon(file.getPath());
        Image scaledImage = rawIcon.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaledImage);
    }

}
