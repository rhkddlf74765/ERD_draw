package com.example.ERD_generator.controller.docs;

import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * 문서 그림 파일이 준비되었는지 알려 준다.
 * 문서의 그림 자리는 파일명(data-image)을 미리 정해 두고, static/docs/images/에 그 파일이 생기면 그림을, 없으면 자리표시를 그린다.
 * 서버에서 확인하는 이유: 브라우저가 없는 그림을 요청해 404가 나거나, 자리표시가 그림으로 바뀌며 화면이 흔들리지 않게 하기 위해서다.
 * 템플릿에서는 {@code ${@docsImages.exists('er-diagram-legend.svg')}}로 부른다.
 */
@Component("docsImages")
public class DocsImages {

    /** 브라우저에서 그림을 여는 주소의 앞부분 */
    public static final String URL_PREFIX = "/docs/images/";

    private static final String RESOURCE_DIR = "static/docs/images/";

    /** 경로를 벗어나는 이름(../ 등)을 막기 위해 소문자, 숫자, -로 된 이름과 그림 확장자만 받는다 */
    private static final Pattern FILE_NAME = Pattern.compile("[a-z0-9][a-z0-9-]*\\.(svg|png|webp|gif|jpg)");

    /**
     * 그림 파일이 static/docs/images/에 있는지 확인한다.
     *
     * @param fileName 그림 파일명 (예: "er-diagram-legend.svg")
     * @return 파일이 있으면 true. 이름 형식이 맞지 않으면 찾지 않고 false
     */
    public boolean exists(String fileName) {
        if (fileName == null || !FILE_NAME.matcher(fileName).matches()) {
            return false;
        }
        return new ClassPathResource(RESOURCE_DIR + fileName).exists();
    }
}
