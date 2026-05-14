package com.jsp.ecommerce.helper;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Component
public class CloudinaryHelper {

    @Value("${cloudinary.cloud_name}")
    private String cloudName;

    @Value("${cloudinary.api_key}")
    private String apiKey;

    @Value("${cloudinary.api_secret}")
    private String apiSecret;

    public String saveImage(MultipartFile image) {

        String url = "cloudinary://"
                + apiKey + ":"
                + apiSecret + "@"
                + cloudName;

        Cloudinary cloudinary = new Cloudinary(url);

        try {

            byte[] picture = new byte[image.getBytes().length];
            picture = image.getBytes();

            return (String) cloudinary.uploader()
                    .upload(picture,
                            ObjectUtils.asMap("folder", "ecommerce"))
                    .get("url");

        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}