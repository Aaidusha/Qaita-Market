package kz.qaita.application.service;
import kz.qaita.domain.*;
import kz.qaita.application.port.AccountRepository;
import java.util.*;
public final class AccountService {
    private final AccountRepository repository;
    public AccountService(AccountRepository repository){this.repository=repository;}
    public User login(String login,char[] pass)throws DatabaseException,ValidationException{
        try{
            var data=repository.findByLogin(login.strip().toLowerCase(Locale.ROOT));
            if(data.isEmpty()||!PasswordHasher.verify(pass,data.get().salt(),data.get().hash()))
                throw new ValidationException("Логин немесе құпиясөз дұрыс емес.");
            return data.get().user();
        }finally{Arrays.fill(pass,'\0');}
    }
    public User register(String login,char[] pass,String name,String phone,String city)throws DatabaseException,ValidationException{
        try{
            login=login.strip().toLowerCase(Locale.ROOT);name=name.strip();phone=phone.strip();city=city.strip();
            if(!login.matches("[a-z0-9._-]{3,32}"))throw new ValidationException("Логин 3–32 латын әрпінен, цифрдан тұруы керек.");
            if(pass.length<6 || pass.length>128)throw new ValidationException("Құпиясөз 6–128 таңба болуы керек.");
            if(name.length()<2||name.length()>80||city.isBlank()||city.length()>80||!phone.matches("[+0-9 ()-]{7,24}")||phone.replaceAll("[^0-9]","").length()<7)
                throw new ValidationException("Аты, қала және телефонды дұрыс енгізіңіз.");
            String salt=PasswordHasher.salt();
            return repository.register(login,name,phone,city,salt,PasswordHasher.hash(pass,salt));
        }finally{Arrays.fill(pass,'\0');}
    }
}
