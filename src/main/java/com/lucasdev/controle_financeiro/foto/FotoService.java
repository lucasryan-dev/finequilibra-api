package com.lucasdev.controle_financeiro.foto;

import com.cloudinary.Cloudinary;
import com.cloudinary.Transformation;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class FotoService {

    private final Cloudinary cloudinary;
    private final String pasta;

    public FotoService(Cloudinary cloudinary, @Value("${cloudinary.pasta}") String pasta) {
        this.cloudinary = cloudinary;
        this.pasta = pasta;
    }
    public String enviarFotoPerfil(MultipartFile arquivo, Long usuarioId) {
        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(
                    arquivo.getBytes(),
                    ObjectUtils.asMap(
                            "resource_type", "image",             // o Cloudinary confere se é mesmo uma imagem
                            "folder", pasta,
                            "public_id", "usuario-" + usuarioId, // um nome fixo por usuário
                            "overwrite", true,                    // a foto nova substitui a antiga
                            "transformation", new Transformation<>()
                                    .width(400).height(400).crop("fill").gravity("face")
                    )
            );
            return (String) resultado.get("secure_url");
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível enviar a foto", e);
        }
    }
}