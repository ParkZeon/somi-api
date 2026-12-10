package com.somi.somi_api.wishlist;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.somi.somi_api.PlainTextResultConverter;

/** MCP tool over the wishlist dashboard. */
@Component
public class WishlistTools {

    private final WishlistService wishlist;

    public WishlistTools(WishlistService wishlist) {
        this.wishlist = wishlist;
    }

    @Tool(name = "list_wishlist", resultConverter = PlainTextResultConverter.class,
          description = "List the boss's wishlist (things to buy) with budget, target month, reasons, concerns and "
                  + "whether each item is due for review (not reviewed for 30+ days). Sorted by priority, then "
                  + "target month. Also returns a count per status for the whole list. Read-only.")
    public WishlistService.Result listWishlist(
            @ToolParam(description = "Filter: 'active' (default, excludes bought and dropped), 'all', or one of "
                    + "idea, researching, decided, bought, dropped.", required = false)
            String status) {
        return wishlist.list(status);
    }
}
