package com.zenzone.controller;

import com.zenzone.exception.BusinessException;
import com.zenzone.exception.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ModelAndView notFound(NotFoundException exception) {
        ModelAndView view = new ModelAndView("error");
        view.setStatus(HttpStatus.NOT_FOUND);
        view.addObject("status", 404);
        view.addObject("error", "Bulunamadı");
        view.addObject("message", exception.getMessage());
        return view;
    }

    @ExceptionHandler(BusinessException.class)
    public ModelAndView business(BusinessException exception) {
        ModelAndView view = new ModelAndView("error");
        view.setStatus(HttpStatus.BAD_REQUEST);
        view.addObject("status", 400);
        view.addObject("error", "İşlem tamamlanamadı");
        view.addObject("message", exception.getMessage());
        return view;
    }
}
