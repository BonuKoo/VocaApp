package android.example.app.controller;

import android.example.app.dto.request.AccountCreateRequestDto;
import android.example.app.dto.request.AccountUpdateRequestDto;
import android.example.app.dto.response.AccountResponseDto;
import android.example.app.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountResponseDto> register(@Valid @RequestBody AccountCreateRequestDto requestDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.register(requestDto));
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<AccountResponseDto> getAccount(@PathVariable Long accountId) {
        return ResponseEntity.ok(accountService.getAccount(accountId));
    }

    @PutMapping("/{accountId}")
    public ResponseEntity<AccountResponseDto> updateAccount(
            @PathVariable Long accountId,
            @Valid @RequestBody AccountUpdateRequestDto requestDto
    ) {
        return ResponseEntity.ok(accountService.updateAccount(accountId, requestDto));
    }

    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> deleteAccount(@PathVariable Long accountId) {
        accountService.deleteAccount(accountId);
        return ResponseEntity.noContent().build();
    }
}
